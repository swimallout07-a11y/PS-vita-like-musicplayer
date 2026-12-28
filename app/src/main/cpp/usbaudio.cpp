// USB オーディオ (アイソクロナス転送) を usbfs で直接送る。Android のオーディオ機能を通さない。
#include <jni.h>
#include <linux/usbdevice_fs.h>
#include <sys/ioctl.h>
#include <sys/resource.h>
#include <sys/syscall.h>
#include <pthread.h>
#include <unistd.h>
#include <errno.h>
#include <string.h>
#include <stdlib.h>
#include <mutex>
#include <vector>
#include <android/log.h>

#define TAG "UsbAudio"
#define LOGE(...) __android_log_print(ANDROID_LOG_ERROR, TAG, __VA_ARGS__)
#define LOGI(...) __android_log_print(ANDROID_LOG_INFO, TAG, __VA_ARGS__)

struct UrbSlot {
    usbdevfs_urb* u = nullptr;
    uint8_t* buf = nullptr;
    int realFrames = 0;
    unsigned long epoch = 0;
    bool inflight = false;
};

struct Ctx {
    int fd = -1, ep = 0, rate = 0, frameBytes = 4, maxPacket = 0, pps = 1000, pktPerUrb = 4, nUrb = 6;
    std::vector<UrbSlot> slots;
    std::mutex m;
    std::vector<uint8_t> ring;
    size_t head = 0, tail = 0, count = 0;
    bool paused = true, running = false, dead = false;
    long long completed = 0;
    unsigned long epoch = 0;
    double acc = 0;
    int speed = 0;
    long long underrun = 0, isoErr = 0, reaped = 0;
    int firstIsoStatus = 0, lastErrno = 0;
    pthread_t th;
    bool threadStarted = false;
};

static void fillUrb(Ctx* c, UrbSlot& s) {
    std::lock_guard<std::mutex> lk(c->m);
    int off = 0, real = 0;
    for (int p = 0; p < c->pktPerUrb; p++) {
        c->acc += (double)c->rate / (double)c->pps;
        int frames = (int)c->acc;
        c->acc -= frames;
        if (frames * c->frameBytes > c->maxPacket) frames = c->maxPacket / c->frameBytes;
        int bytes = frames * c->frameBytes;
        int take = 0;
        if (!c->paused && c->count > 0) {
            int availFrames = (int)(c->count / c->frameBytes);
            int k = availFrames < frames ? availFrames : frames;
            take = k * c->frameBytes;
            for (int i = 0; i < take; i++) {
                s.buf[off + i] = c->ring[c->tail];
                c->tail = (c->tail + 1) % c->ring.size();
            }
            c->count -= take;
            real += k;
        }
        if (take < bytes) {
            memset(s.buf + off + take, 0, bytes - take);
            if (!c->paused) c->underrun += (bytes - take) / c->frameBytes;
        }
        s.u->iso_frame_desc[p].length = bytes;
        s.u->iso_frame_desc[p].actual_length = 0;
        s.u->iso_frame_desc[p].status = 0;
        off += bytes;
    }
    s.u->buffer_length = off;
    s.u->actual_length = 0;
    s.u->status = 0;
    s.u->error_count = 0;
    s.realFrames = real;
    s.epoch = c->epoch;
}

static void* worker(void* arg) {
    Ctx* c = (Ctx*)arg;
    setpriority(PRIO_PROCESS, (id_t)syscall(SYS_gettid), -16);
    int inflight = 0;
    for (auto& s : c->slots) {
        fillUrb(c, s);
        if (ioctl(c->fd, USBDEVFS_SUBMITURB, s.u) == 0) { s.inflight = true; inflight++; }
        else { LOGE("submit failed errno=%d", errno); }
    }
    if (inflight == 0) { std::lock_guard<std::mutex> lk(c->m); c->dead = true; return nullptr; }
    while (inflight > 0) {
        void* done = nullptr;
        int r = ioctl(c->fd, USBDEVFS_REAPURB, &done);
        if (r < 0) {
            if (errno == EINTR) continue;
            if (errno == EAGAIN) { usleep(1000); continue; }
            LOGE("reap failed errno=%d", errno);
            std::lock_guard<std::mutex> lk(c->m);
            c->lastErrno = errno;
            c->dead = true;
            break;
        }
        UrbSlot* s = nullptr;
        for (auto& x : c->slots) if (x.u == (usbdevfs_urb*)done) { s = &x; break; }
        if (!s) continue;
        s->inflight = false;
        inflight--;
        bool run;
        {
            std::lock_guard<std::mutex> lk(c->m);
            if (s->epoch == c->epoch) c->completed += s->realFrames;
            c->reaped++;
            for (int p = 0; p < c->pktPerUrb; p++) {
                int st = s->u->iso_frame_desc[p].status;
                if (st != 0) { c->isoErr++; if (c->firstIsoStatus == 0) c->firstIsoStatus = st; }
            }
            run = c->running;
        }
        if (!run) continue;
        fillUrb(c, *s);
        if (ioctl(c->fd, USBDEVFS_SUBMITURB, s->u) == 0) { s->inflight = true; inflight++; }
        else {
            LOGE("resubmit failed errno=%d", errno);
            std::lock_guard<std::mutex> lk(c->m);
            c->lastErrno = errno;
            c->dead = true;
        }
    }
    return nullptr;
}

extern "C" {

JNIEXPORT jlong JNICALL Java_com_swimallout_vitaplayer_UsbNative_nOpen(
        JNIEnv*, jobject, jint fd, jint ep, jint maxPacket, jint interval, jint rate, jint frameBytes, jint ringMs) {
    Ctx* c = new Ctx();
    c->fd = fd; c->ep = ep; c->rate = rate; c->frameBytes = frameBytes; c->maxPacket = maxPacket;
    int speed = ioctl(fd, USBDEVFS_GET_SPEED, 0);
    c->speed = speed;
    // 速度が分からないときは、高速 (UAC2 は高速以上) とみなす
    int base = (speed < 0 || speed >= 3) ? 8000 : 1000;
    int iv = interval < 1 ? 1 : (interval > 16 ? 16 : interval);
    c->pps = base >> (iv - 1);
    if (c->pps < 1) c->pps = 1;
    // 1 つの URB で約 4ms 分
    c->pktPerUrb = c->pps / 250; if (c->pktPerUrb < 1) c->pktPerUrb = 1; if (c->pktPerUrb > 64) c->pktPerUrb = 64;
    c->nUrb = 16;
    size_t ringBytes = (size_t)((long long)rate * ringMs / 1000) * frameBytes;
    c->ring.assign(ringBytes, 0);
    c->slots.resize(c->nUrb);
    for (auto& s : c->slots) {
        size_t sz = sizeof(usbdevfs_urb) + sizeof(usbdevfs_iso_packet_desc) * c->pktPerUrb;
        s.u = (usbdevfs_urb*)calloc(1, sz);
        s.buf = (uint8_t*)calloc(1, (size_t)c->maxPacket * c->pktPerUrb);
        s.u->type = USBDEVFS_URB_TYPE_ISO;
        s.u->endpoint = (unsigned char)ep;
        s.u->flags = USBDEVFS_URB_ISO_ASAP;
        s.u->buffer = s.buf;
        s.u->number_of_packets = c->pktPerUrb;
        s.u->usercontext = &s;
    }
    c->running = true;
    if (pthread_create(&c->th, nullptr, worker, c) != 0) {
        LOGE("thread create failed");
        for (auto& s : c->slots) { free(s.u); free(s.buf); }
        delete c;
        return 0;
    }
    c->threadStarted = true;
    LOGI("open rate=%d frameBytes=%d maxPacket=%d pps=%d pktPerUrb=%d speed=%d", rate, frameBytes, maxPacket, c->pps, c->pktPerUrb, speed);
    return (jlong)c;
}

JNIEXPORT jint JNICALL Java_com_swimallout_vitaplayer_UsbNative_nWrite(JNIEnv* env, jobject, jlong h, jbyteArray arr, jint off, jint len) {
    Ctx* c = (Ctx*)h;
    std::lock_guard<std::mutex> lk(c->m);
    size_t cap = c->ring.size();
    size_t n = (size_t)len;
    if (n > cap - c->count) n = cap - c->count;
    n -= n % c->frameBytes;
    if (n == 0) return 0;
    jbyte* p = env->GetByteArrayElements(arr, nullptr);
    for (size_t i = 0; i < n; i++) {
        c->ring[c->head] = (uint8_t)p[off + i];
        c->head = (c->head + 1) % cap;
    }
    env->ReleaseByteArrayElements(arr, p, JNI_ABORT);
    c->count += n;
    return (jint)n;
}

JNIEXPORT jint JNICALL Java_com_swimallout_vitaplayer_UsbNative_nFree(JNIEnv*, jobject, jlong h) {
    Ctx* c = (Ctx*)h; std::lock_guard<std::mutex> lk(c->m);
    return (jint)(c->ring.size() - c->count);
}
JNIEXPORT jint JNICALL Java_com_swimallout_vitaplayer_UsbNative_nBuffered(JNIEnv*, jobject, jlong h) {
    Ctx* c = (Ctx*)h; std::lock_guard<std::mutex> lk(c->m);
    return (jint)c->count;
}
JNIEXPORT void JNICALL Java_com_swimallout_vitaplayer_UsbNative_nPaused(JNIEnv*, jobject, jlong h, jboolean p) {
    Ctx* c = (Ctx*)h; std::lock_guard<std::mutex> lk(c->m); c->paused = p;
}
JNIEXPORT void JNICALL Java_com_swimallout_vitaplayer_UsbNative_nFlush(JNIEnv*, jobject, jlong h) {
    Ctx* c = (Ctx*)h; std::lock_guard<std::mutex> lk(c->m);
    c->head = c->tail = 0; c->count = 0; c->epoch++; c->completed = 0;
}
JNIEXPORT jlong JNICALL Java_com_swimallout_vitaplayer_UsbNative_nPlayed(JNIEnv*, jobject, jlong h) {
    Ctx* c = (Ctx*)h; std::lock_guard<std::mutex> lk(c->m); return c->completed;
}
JNIEXPORT jboolean JNICALL Java_com_swimallout_vitaplayer_UsbNative_nDead(JNIEnv*, jobject, jlong h) {
    Ctx* c = (Ctx*)h; std::lock_guard<std::mutex> lk(c->m); return c->dead;
}
JNIEXPORT jlongArray JNICALL Java_com_swimallout_vitaplayer_UsbNative_nStats(JNIEnv* env, jobject, jlong h) {
    Ctx* c = (Ctx*)h; std::lock_guard<std::mutex> lk(c->m);
    jlong v[8] = { c->speed, c->pps, c->pktPerUrb, c->underrun, c->isoErr, c->firstIsoStatus, c->lastErrno, c->reaped };
    jlongArray r = env->NewLongArray(8);
    env->SetLongArrayRegion(r, 0, 8, v);
    return r;
}

JNIEXPORT void JNICALL Java_com_swimallout_vitaplayer_UsbNative_nClose(JNIEnv*, jobject, jlong h) {
    Ctx* c = (Ctx*)h;
    { std::lock_guard<std::mutex> lk(c->m); c->running = false; }
    for (auto& s : c->slots) if (s.inflight) ioctl(c->fd, USBDEVFS_DISCARDURB, s.u);
    if (c->threadStarted) pthread_join(c->th, nullptr);
    for (auto& s : c->slots) { free(s.u); free(s.buf); }
    delete c;
}

} // extern "C"
