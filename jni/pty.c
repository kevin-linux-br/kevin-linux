/* Kevin Linux - PTY proprio (JNI). Codigo nosso, escrito do zero.
 * Abre um pseudo-terminal, faz fork/exec do proot com o terminal
 * controlador e devolve o fd mestre para o Java ler/escrever. */
#define _GNU_SOURCE
#include <jni.h>
#include <stdlib.h>
#include <string.h>
#include <unistd.h>
#include <fcntl.h>
#include <errno.h>
#include <signal.h>
#include <termios.h>
#include <sys/ioctl.h>
#include <sys/types.h>
#include <sys/wait.h>

static char **jstr_array(JNIEnv *env, jobjectArray arr, int *count) {
    jsize n = (*env)->GetArrayLength(env, arr);
    char **out = calloc(n + 1, sizeof(char *));
    for (jsize i = 0; i < n; i++) {
        jstring s = (jstring)(*env)->GetObjectArrayElement(env, arr, i);
        const char *utf = (*env)->GetStringUTFChars(env, s, NULL);
        out[i] = strdup(utf);
        (*env)->ReleaseStringUTFChars(env, s, utf);
        (*env)->DeleteLocalRef(env, s);
    }
    *count = n;
    return out;
}

/* Retorna fd mestre (>=0) ou -1. pidOut[0] recebe o pid do filho. */
JNIEXPORT jint JNICALL
Java_br_kevin_linux_Pty_criar(JNIEnv *env, jclass cls, jint cols, jint rows,
                              jobjectArray argvJ, jobjectArray envJ,
                              jstring cwdJ, jintArray pidOut) {
    int argc, envc;
    char **argv = jstr_array(env, argvJ, &argc);
    char **envp = jstr_array(env, envJ, &envc);
    const char *cwd = (*env)->GetStringUTFChars(env, cwdJ, NULL);
    char *cwdCopy = strdup(cwd);
    (*env)->ReleaseStringUTFChars(env, cwdJ, cwd);

    int master = posix_openpt(O_RDWR | O_NOCTTY);
    if (master < 0) return -1;
    if (grantpt(master) != 0 || unlockpt(master) != 0) { close(master); return -1; }
    char *slaveName = ptsname(master);
    if (!slaveName) { close(master); return -1; }
    char slaveCopy[128];
    strncpy(slaveCopy, slaveName, sizeof(slaveCopy) - 1);
    slaveCopy[sizeof(slaveCopy) - 1] = 0;

    struct winsize ws;
    memset(&ws, 0, sizeof(ws));
    ws.ws_col = (unsigned short)cols;
    ws.ws_row = (unsigned short)rows;
    ioctl(master, TIOCSWINSZ, &ws);

    pid_t pid = fork();
    if (pid < 0) { close(master); return -1; }
    if (pid == 0) {
        /* filho */
        close(master);
        setsid();
        int slave = open(slaveCopy, O_RDWR);
        if (slave < 0) _exit(127);
        ioctl(slave, TIOCSCTTY, 0);
        dup2(slave, 0);
        dup2(slave, 1);
        dup2(slave, 2);
        if (slave > 2) close(slave);
        signal(SIGPIPE, SIG_DFL);
        signal(SIGCHLD, SIG_DFL);
        if (chdir(cwdCopy) != 0) { /* segue mesmo assim */ }
        execve(argv[0], argv, envp);
        _exit(127);
    }
    jint p = (jint)pid;
    (*env)->SetIntArrayRegion(env, pidOut, 0, 1, &p);
    return master;
}

JNIEXPORT jint JNICALL
Java_br_kevin_linux_Pty_ler(JNIEnv *env, jclass cls, jint fd, jbyteArray buf) {
    jsize len = (*env)->GetArrayLength(env, buf);
    jbyte *b = (*env)->GetByteArrayElements(env, buf, NULL);
    ssize_t n;
    do { n = read(fd, b, len); } while (n < 0 && errno == EINTR);
    (*env)->ReleaseByteArrayElements(env, buf, b, 0);
    return (jint)n;
}

JNIEXPORT jint JNICALL
Java_br_kevin_linux_Pty_escrever(JNIEnv *env, jclass cls, jint fd, jbyteArray buf, jint len) {
    jbyte *b = (*env)->GetByteArrayElements(env, buf, NULL);
    ssize_t total = 0;
    while (total < len) {
        ssize_t n = write(fd, b + total, len - total);
        if (n < 0) {
            if (errno == EINTR) continue;
            break;
        }
        total += n;
    }
    (*env)->ReleaseByteArrayElements(env, buf, b, JNI_ABORT);
    return (jint)total;
}

JNIEXPORT void JNICALL
Java_br_kevin_linux_Pty_redimensionar(JNIEnv *env, jclass cls, jint fd, jint cols, jint rows) {
    struct winsize ws;
    memset(&ws, 0, sizeof(ws));
    ws.ws_col = (unsigned short)cols;
    ws.ws_row = (unsigned short)rows;
    ioctl(fd, TIOCSWINSZ, &ws);
}

JNIEXPORT void JNICALL
Java_br_kevin_linux_Pty_fechar(JNIEnv *env, jclass cls, jint fd) {
    if (fd >= 0) close(fd);
}

/* 1 = terminou, 0 = rodando */
JNIEXPORT jint JNICALL
Java_br_kevin_linux_Pty_terminou(JNIEnv *env, jclass cls, jint pid) {
    int status;
    pid_t r = waitpid(pid, &status, WNOHANG);
    return (r == pid || (r < 0 && errno == ECHILD)) ? 1 : 0;
}

JNIEXPORT void JNICALL
Java_br_kevin_linux_Pty_matar(JNIEnv *env, jclass cls, jint pid) {
    if (pid > 0) {
        kill(-pid, SIGKILL);
        kill(pid, SIGKILL);
        int status;
        waitpid(pid, &status, 0);
    }
}
