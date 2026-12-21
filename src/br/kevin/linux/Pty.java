package br.kevin.linux;

/** Ponte JNI para o pseudo-terminal (jni/pty.c, codigo nosso). */
public class Pty {
    static { System.loadLibrary("kevinpty"); }

    public static native int criar(int cols, int rows, String[] argv, String[] env,
                                   String cwd, int[] pidOut);
    public static native int ler(int fd, byte[] buf);
    public static native int escrever(int fd, byte[] buf, int len);
    public static native void redimensionar(int fd, int cols, int rows);
    public static native void fechar(int fd);
    public static native int terminou(int pid);
    public static native void matar(int pid);
}
