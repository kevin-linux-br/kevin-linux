package br.kevin.linux;

import android.Manifest;
import android.app.Activity;
import android.app.ActivityManager;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.hardware.camera2.CameraCharacteristics;
import android.hardware.camera2.CameraManager;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.net.Uri;
import android.net.wifi.WifiInfo;
import android.net.wifi.WifiManager;
import android.os.Bundle;
import android.os.Looper;
import android.provider.MediaStore;
import android.os.BatteryManager;
import android.os.StatFs;
import android.os.SystemClock;
import android.system.Os;
import android.util.Base64;

import com.getcapacitor.JSArray;
import com.getcapacitor.JSObject;
import com.getcapacitor.Plugin;
import com.getcapacitor.PluginCall;
import com.getcapacitor.PluginMethod;
import com.getcapacitor.annotation.CapacitorPlugin;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.FileReader;
import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.core.content.FileProvider;

import org.tukaani.xz.XZInputStream;

/**
 * Kevin Linux - plugin Java proprio.
 * A tela e web (assets/public/index.html) com area de trabalho leve nossa;
 * o Linux de verdade roda via proot (sem root). A distribuicao e escolhida
 * na tela (Alpine, Ubuntu, Debian, Void ou Arch), baixada dentro do app da
 * fonte oficial/publica, SHA-256 conferido, terminal em PTY proprio.
 * Trocar de distribuicao so substitui a atual depois que a nova baixou,
 * conferiu e extraiu inteira - a atual nao e apagada antes disso.
 * Sem X pesado: a parte grafica e a nossa area de trabalho ligada ao
 * terminal e aos arquivos reais do Linux escolhido.
 */
@CapacitorPlugin(name = "KevinLinux")
public class KevinLinuxPlugin extends Plugin {
    static class Distro {
        final String id, nome, url, sha256, formato, gerenciador, shell;
        final long bytes;
        Distro(String id, String nome, String url, long bytes, String sha256,
               String formato, String gerenciador, String shell) {
            this.id = id; this.nome = nome; this.url = url; this.bytes = bytes;
            this.sha256 = sha256; this.formato = formato;
            this.gerenciador = gerenciador; this.shell = shell;
        }
    }

    // Fontes oficiais/publicas aarch64, URL + tamanho + SHA-256 conferidos
    // em 2026-12-20 (download completo e hash igual ao publicado).
    static final Distro[] DISTROS = {
        new Distro("alpine", "Alpine Linux 3.21.9",
            "https://dl-cdn.alpinelinux.org/alpine/v3.21/releases/aarch64/alpine-minirootfs-3.21.9-aarch64.tar.gz",
            3830409L,
            "a389940ee42579ead202fb91607fb25698a58a3a5b55c15b4603e5d39cfa4492",
            "gz", "apk", "/bin/sh"),
        new Distro("ubuntu", "Ubuntu 24.04.5 LTS",
            "https://cdimage.ubuntu.com/ubuntu-base/releases/24.04/release/ubuntu-base-24.04.5-base-arm64.tar.gz",
            29936675L,
            "a91d5a93010193712d346d761372b7c9db6dfcf093893161c64ca107f05914f2",
            "gz", "apt", "/bin/bash"),
        new Distro("void", "Void Linux",
            "https://repo-default.voidlinux.org/live/current/void-aarch64-ROOTFS-20250202.tar.xz",
            45789416L,
            "01a30f17ae06d4d5b322cd579ca971bc479e02cc284ec1e5a4255bea6bac3ce6",
            "xz", "xbps", "/bin/bash"),
        new Distro("debian", "Debian 12 (bookworm)",
            "https://images.linuxcontainers.org/images/debian/bookworm/arm64/default/20261218_05%3A24/rootfs.tar.xz",
            94956700L,
            "d5fe965b685b9abcb8948395d081260169066c435951cdadd07160cd310ac8b4",
            "xz", "apt", "/bin/bash"),
        new Distro("arch", "Arch Linux ARM",
            "https://images.linuxcontainers.org/images/archlinux/current/arm64/default/20261218_04%3A18/rootfs.tar.xz",
            179941980L,
            "84c8ced4d0fe0a69813183d3fa6d2ea853f7be7fd3e5620ba2c3648072da7017",
            "xz", "pacman", "/bin/bash"),
    };

    static Distro distroPorId(String id) {
        if (id != null) for (Distro d : DISTROS) if (d.id.equals(id)) return d;
        return null;
    }

    volatile boolean cancelDownload = false;
    volatile boolean downloading = false;
    volatile long dlBytes = 0;
    volatile String dlFase = "";
    volatile String dlErro = "";
    volatile Distro dlDistro = null;
    volatile long dlArquivos = 0;

    volatile int termFd = -1;
    volatile int termPid = -1;
    Thread termReader;

    File baseDir() { return getContext().getFilesDir(); }
    File rootfs() { return new File(baseDir(), "rootfs"); }
    File rootfsNovo() { return new File(baseDir(), "rootfs-novo"); }
    File rootfsVelho() { return new File(baseDir(), "rootfs-velho"); }
    File pacoteFile(Distro d) {
        return new File(baseDir(), "pacote-" + d.id + ".tar." + d.formato);
    }
    File marker() { return new File(rootfs(), ".kevin-instalado"); }
    boolean instalado() {
        return marker().exists() &&
            (new File(rootfs(), "etc/os-release").exists() ||
             ehLink(new File(rootfs(), "etc/os-release")) ||
             new File(rootfs(), "bin/busybox").exists());
    }
    Distro distroInstalada() {
        if (!instalado()) return null;
        try {
            InputStream in = new FileInputStream(marker());
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[512];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
            String primeira = new String(bos.toByteArray(), StandardCharsets.UTF_8)
                .split("\n")[0].trim();
            Distro d = distroPorId(primeira);
            if (d != null) return d;
        } catch (Exception e) { /* marcador antigo da 1.0 */ }
        return DISTROS[0]; // 1.0 so tinha Alpine
    }
    String nativeDir() { return getContext().getApplicationInfo().nativeLibraryDir; }

    JSObject estadoObj() {
        JSObject o = new JSObject();
        Distro atual = distroInstalada();
        o.put("instalado", atual != null);
        o.put("distroId", atual != null ? atual.id : "");
        o.put("distro", atual != null ? atual.nome : "");
        o.put("gerenciador", atual != null ? atual.gerenciador : "");
        o.put("baixando", downloading);
        o.put("baixandoId", dlDistro != null ? dlDistro.id : "");
        o.put("baixandoNome", dlDistro != null ? dlDistro.nome : "");
        o.put("bytes", dlBytes);
        o.put("total", dlDistro != null ? dlDistro.bytes : 0);
        o.put("arquivos", dlArquivos);
        o.put("fase", dlFase);
        o.put("erro", dlErro);
        o.put("terminalRodando", termFd >= 0);
        JSArray lista = new JSArray();
        for (Distro d : DISTROS) {
            JSObject item = new JSObject();
            item.put("id", d.id);
            item.put("nome", d.nome);
            item.put("bytes", d.bytes);
            item.put("gerenciador", d.gerenciador);
            File pacote = pacoteFile(d);
            item.put("parcialBytes", pacote.exists() ? pacote.length() : 0);
            item.put("instalada", atual != null && atual.id.equals(d.id));
            lista.put(item);
        }
        o.put("distros", lista);
        return o;
    }

    @PluginMethod
    public void estado(PluginCall call) { call.resolve(estadoObj()); }

    @PluginMethod
    public void abrirNavegador(PluginCall call) {
        // Navegador nativo (WebView) dentro do app: nao sofre o bloqueio de
        // iframe e nada sai para o navegador de fora sem o usuario pedir.
        Intent intencao = new Intent(getContext(), NavegadorActivity.class);
        String url = call.getString("url", "");
        if (url != null && !url.isEmpty()) intencao.putExtra("url", url);
        getActivity().startActivity(intencao);
        call.resolve();
    }

    void progresso() { notifyListeners("progresso", estadoObj()); }

    @PluginMethod
    public void baixar(PluginCall call) {
        if (downloading) { call.resolve(estadoObj()); return; }
        final Distro d = distroPorId(call.getString("distro", "alpine"));
        if (d == null) { call.reject("Distribuicao desconhecida."); return; }
        Distro atual = distroInstalada();
        if (atual != null && atual.id.equals(d.id)) { call.resolve(estadoObj()); return; }
        cancelDownload = false;
        dlErro = "";
        dlBytes = 0;
        dlArquivos = 0;
        dlDistro = d;
        downloading = true;
        new Thread(new Runnable() {
            public void run() {
                try {
                    baixarEInstalar(d);
                } catch (Exception e) {
                    if (!cancelDownload) dlErro = mensagemAmigavel(e);
                } finally {
                    downloading = false;
                    dlFase = "";
                    progresso();
                }
            }
        }, "kevin-linux-download").start();
        call.resolve(estadoObj());
    }

    String mensagemAmigavel(Exception e) {
        String m = e.getMessage();
        if (m == null) m = e.getClass().getSimpleName();
        return m;
    }

    void baixarEInstalar(Distro d) throws Exception {
        File tar = pacoteFile(d);
        // Retomada: se ja baixou tudo e o SHA confere, pula o download.
        if (!(tar.exists() && tar.length() == d.bytes && sha256(tar).equals(d.sha256))) {
            dlFase = "baixando";
            baixarComRetomada(tar, d);
            if (cancelDownload) return;
            dlFase = "conferindo";
            progresso();
            String sha = sha256(tar);
            if (!sha.equals(d.sha256)) {
                tar.delete();
                throw new IOException("O arquivo baixado nao conferiu (SHA-256). Apaguei e voce pode tentar de novo.");
            }
        }
        // Extrai ao lado: a distribuicao atual so e substituida no fim,
        // depois que a nova estiver inteira e preparada.
        dlFase = "instalando";
        dlBytes = d.bytes;
        dlArquivos = 0;
        progresso();
        File novo = rootfsNovo();
        apagarRecursivo(novo);
        novo.mkdirs();
        try {
            extrairTar(tar, novo, d.formato);
            if (cancelDownload) { apagarRecursivo(novo); return; }
            prepararRootfs(novo, d);
            escreverTexto(new File(novo, ".kevin-instalado"), d.id + "\n" + d.nome + "\n");
        } catch (Exception e) {
            apagarRecursivo(novo);
            throw e;
        }
        pararTerminalInterno();
        File atual = rootfs();
        File velho = rootfsVelho();
        apagarRecursivo(velho);
        if (atual.exists() && !atual.renameTo(velho)) {
            apagarRecursivo(novo);
            throw new IOException("Nao consegui trocar a distribuicao antiga. Nada foi apagado.");
        }
        if (!novo.renameTo(atual)) {
            if (velho.exists()) velho.renameTo(atual);
            throw new IOException("Nao consegui colocar a distribuicao nova no lugar.");
        }
        apagarRecursivo(velho);
        tar.delete();
        dlFase = "pronto";
        progresso();
    }

    void baixarComRetomada(File tar, Distro d) throws Exception {
        long jaTem = tar.exists() ? tar.length() : 0;
        if (jaTem > d.bytes) { tar.delete(); jaTem = 0; }
        HttpURLConnection c = (HttpURLConnection) new URL(d.url).openConnection();
        c.setConnectTimeout(20000);
        c.setReadTimeout(60000);
        c.setRequestProperty("User-Agent", "KevinLinux/2.0");
        if (jaTem > 0) c.setRequestProperty("Range", "bytes=" + jaTem + "-");
        int code = c.getResponseCode();
        boolean retomou = (code == 206);
        if (code != 200 && code != 206) {
            c.disconnect();
            throw new IOException("O servidor respondeu " + code + ". Tente de novo mais tarde.");
        }
        if (!retomou) jaTem = 0;
        dlBytes = jaTem;
        InputStream in = new BufferedInputStream(c.getInputStream());
        FileOutputStream out = new FileOutputStream(tar, retomou);
        byte[] buf = new byte[65536];
        long ultimoAviso = 0;
        try {
            int n;
            while ((n = in.read(buf)) > 0) {
                if (cancelDownload) break;
                out.write(buf, 0, n);
                dlBytes += n;
                long agora = System.currentTimeMillis();
                if (agora - ultimoAviso > 250) { ultimoAviso = agora; progresso(); }
            }
            out.flush();
        } finally {
            out.close();
            in.close();
            c.disconnect();
        }
        if (!cancelDownload && tar.length() != d.bytes) {
            throw new IOException("Download incompleto (" + tar.length() + " de " + d.bytes +
                " bytes). Toque em baixar de novo que ele continua de onde parou.");
        }
    }

    String sha256(File f) throws Exception {
        MessageDigest md = MessageDigest.getInstance("SHA-256");
        InputStream in = new BufferedInputStream(new FileInputStream(f));
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) md.update(buf, 0, n);
        in.close();
        StringBuilder sb = new StringBuilder();
        for (byte b : md.digest()) sb.append(String.format("%02x", b));
        return sb.toString();
    }

    // ---------- extracao tar.gz / tar.xz (ustar + pax + GNU longname) ----------
    void extrairTar(File tar, File destino, String formato) throws Exception {
        InputStream bruto = new BufferedInputStream(new FileInputStream(tar));
        InputStream descomprimido = "xz".equals(formato)
            ? new XZInputStream(bruto)
            : new GZIPInputStream(bruto);
        InputStream in = new BufferedInputStream(descomprimido);
        byte[] header = new byte[512];
        String nomeLongo = null;
        String linkLongo = null;
        String paxPath = null;
        String paxLink = null;
        long totalLido = 0;
        while (true) {
            if (cancelDownload) { in.close(); return; }
            int lidos = lerExato(in, header);
            if (lidos < 512) break;
            if (blocoZerado(header)) {
                // pode ser fim; tenta o proximo bloco
                int l2 = lerExato(in, header);
                if (l2 < 512 || blocoZerado(header)) break;
            }
            String nome = texto(header, 0, 100);
            long tamanho = octal(header, 124, 12);
            char tipo = (char) header[156];
            String link = texto(header, 157, 100);
            String prefixo = texto(header, 345, 155);
            if (!prefixo.isEmpty()) nome = prefixo + "/" + nome;
            long modo = octal(header, 100, 8);

            if (tipo == 'L') { nomeLongo = lerTextoBloco(in, tamanho); continue; }
            if (tipo == 'K') { linkLongo = lerTextoBloco(in, tamanho); continue; }
            if (tipo == 'x' || tipo == 'g') {
                String pax = lerTextoBloco(in, tamanho);
                if (tipo == 'x') {
                    paxPath = paxValor(pax, "path");
                    paxLink = paxValor(pax, "linkpath");
                }
                continue;
            }
            if (nomeLongo != null) { nome = nomeLongo; nomeLongo = null; }
            if (linkLongo != null) { link = linkLongo; linkLongo = null; }
            if (paxPath != null) { nome = paxPath; paxPath = null; }
            if (paxLink != null) { link = paxLink; paxLink = null; }

            String limpo = limparCaminho(nome);
            if (limpo == null || limpo.isEmpty()) { pular(in, tamanho); continue; }
            File alvo = new File(destino, limpo);

            if (tipo == '5') {
                alvo.mkdirs();
                pular(in, tamanho);
            } else if (tipo == '2') {
                alvo.getParentFile().mkdirs();
                apagarSeExiste(alvo);
                try { Os.symlink(link, alvo.getAbsolutePath()); } catch (Exception e) { /* segue */ }
                pular(in, tamanho);
            } else if (tipo == '1') {
                alvo.getParentFile().mkdirs();
                apagarSeExiste(alvo);
                File origem = new File(destino, limparCaminho(link));
                boolean ok = false;
                try { Os.link(origem.getAbsolutePath(), alvo.getAbsolutePath()); ok = true; }
                catch (Exception e) { /* tenta copiar */ }
                if (!ok && origem.exists()) copiarArquivo(origem, alvo);
                pular(in, tamanho);
            } else if (tipo == '0' || tipo == 0 || tipo == '7') {
                alvo.getParentFile().mkdirs();
                apagarSeExiste(alvo);
                FileOutputStream out = new FileOutputStream(alvo);
                long restante = tamanho;
                byte[] buf = new byte[65536];
                while (restante > 0) {
                    int quer = (int) Math.min(buf.length, restante);
                    int n = in.read(buf, 0, quer);
                    if (n < 0) break;
                    out.write(buf, 0, n);
                    restante -= n;
                }
                out.close();
                pularRestoBloco(in, tamanho);
                if ((modo & 0111) != 0) alvo.setExecutable(true, false);
                alvo.setReadable(true, false);
                if ((modo & 0200) != 0) alvo.setWritable(true, false);
            } else {
                // dispositivos, fifos etc.: o proot liga /dev de verdade
                pular(in, tamanho);
            }
            totalLido++;
            dlArquivos = totalLido;
            if (totalLido % 200 == 0) progresso();
        }
        in.close();
    }

    int lerExato(InputStream in, byte[] buf) throws IOException {
        int total = 0;
        while (total < buf.length) {
            int n = in.read(buf, total, buf.length - total);
            if (n < 0) break;
            total += n;
        }
        return total;
    }

    boolean blocoZerado(byte[] b) {
        for (byte x : b) if (x != 0) return false;
        return true;
    }

    String texto(byte[] b, int off, int len) {
        int fim = off;
        while (fim < off + len && b[fim] != 0) fim++;
        return new String(b, off, fim - off, StandardCharsets.UTF_8).trim();
    }

    long octal(byte[] b, int off, int len) {
        // base-256 (GNU) para tamanhos grandes
        if ((b[off] & 0x80) != 0) {
            long v = b[off] & 0x7f;
            for (int i = off + 1; i < off + len; i++) v = (v << 8) | (b[i] & 0xff);
            return v;
        }
        String s = texto(b, off, len);
        if (s.isEmpty()) return 0;
        try { return Long.parseLong(s, 8); } catch (Exception e) { return 0; }
    }

    String lerTextoBloco(InputStream in, long tamanho) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        long restante = tamanho;
        byte[] buf = new byte[8192];
        while (restante > 0) {
            int n = in.read(buf, 0, (int) Math.min(buf.length, restante));
            if (n < 0) break;
            bos.write(buf, 0, n);
            restante -= n;
        }
        pularRestoBloco(in, tamanho);
        String s = new String(bos.toByteArray(), StandardCharsets.UTF_8);
        int z = s.indexOf(0);
        return z >= 0 ? s.substring(0, z) : s;
    }

    String paxValor(String pax, String chave) {
        // registros "NN chave=valor\n"
        int i = 0;
        while (i < pax.length()) {
            int esp = pax.indexOf(' ', i);
            if (esp < 0) break;
            int tam;
            try { tam = Integer.parseInt(pax.substring(i, esp)); } catch (Exception e) { break; }
            if (tam <= 0 || i + tam > pax.length()) break;
            String reg = pax.substring(esp + 1, i + tam).trim();
            int eq = reg.indexOf('=');
            if (eq > 0 && reg.substring(0, eq).equals(chave)) return reg.substring(eq + 1);
            i += tam;
        }
        return null;
    }

    void pular(InputStream in, long tamanho) throws IOException {
        long total = tamanho + restoBloco(tamanho);
        byte[] buf = new byte[65536];
        while (total > 0) {
            int n = in.read(buf, 0, (int) Math.min(buf.length, total));
            if (n < 0) break;
            total -= n;
        }
    }

    long restoBloco(long tamanho) {
        long r = tamanho % 512;
        return r == 0 ? 0 : 512 - r;
    }

    void pularRestoBloco(InputStream in, long tamanho) throws IOException {
        long resto = restoBloco(tamanho);
        while (resto > 0) {
            long n = in.skip(resto);
            if (n <= 0) {
                if (in.read() < 0) break;
                resto--;
            } else resto -= n;
        }
    }

    String limparCaminho(String nome) {
        if (nome == null) return null;
        String n = nome.replace('\\', '/');
        while (n.startsWith("./")) n = n.substring(2);
        while (n.startsWith("/")) n = n.substring(1);
        if (n.equals(".") || n.isEmpty()) return "";
        for (String parte : n.split("/")) {
            if (parte.equals("..")) return null;
        }
        return n;
    }

    void apagarSeExiste(File f) {
        if (f.exists() || ehLink(f)) {
            if (f.isDirectory() && !ehLink(f)) apagarRecursivo(f);
            else f.delete();
        }
    }

    boolean ehLink(File f) {
        return java.nio.file.Files.isSymbolicLink(f.toPath());
    }

    void copiarArquivo(File de, File para) throws IOException {
        InputStream in = new FileInputStream(de);
        FileOutputStream out = new FileOutputStream(para);
        byte[] buf = new byte[65536];
        int n;
        while ((n = in.read(buf)) > 0) out.write(buf, 0, n);
        out.close(); in.close();
        para.setExecutable(de.canExecute(), false);
    }

    void apagarRecursivo(File f) {
        if (f == null || !f.exists()) {
            // link quebrado: exists() da false, tenta apagar mesmo assim
            if (f != null) f.delete();
            return;
        }
        File[] filhos = f.listFiles();
        if (filhos != null) for (File filho : filhos) apagarRecursivo(filho);
        f.delete();
    }

    void escreverTexto(File f, String texto) throws IOException {
        f.getParentFile().mkdirs();
        FileOutputStream out = new FileOutputStream(f);
        out.write(texto.getBytes(StandardCharsets.UTF_8));
        out.close();
    }

    void prepararRootfs(File rf, Distro d) throws IOException {
        // DNS: o Android nao expoe /etc/resolv.conf util pro proot.
        // Apaga antes porque em algumas distros e link simbolico.
        apagarSeExiste(new File(rf, "etc/resolv.conf"));
        escreverTexto(new File(rf, "etc/resolv.conf"),
            "nameserver 1.1.1.1\nnameserver 8.8.8.8\n");
        apagarSeExiste(new File(rf, "etc/hosts"));
        escreverTexto(new File(rf, "etc/hosts"),
            "127.0.0.1 localhost\n::1 localhost ip6-localhost\n");
        apagarSeExiste(new File(rf, "etc/hostname"));
        escreverTexto(new File(rf, "etc/hostname"), "kevin-linux\n");
        new File(rf, "root").mkdirs();
        new File(rf, "tmp").mkdirs();
        new File(rf, "dev").mkdirs();
        new File(rf, "proc").mkdirs();
        new File(rf, "sys").mkdirs();
        if ("apt".equals(d.gerenciador)) {
            // O sandbox do apt nao funciona dentro do proot sem root de verdade.
            escreverTexto(new File(rf, "etc/apt/apt.conf.d/99-kevin-linux"),
                "APT::Sandbox::User \"root\";\n");
        }
        if ("pacman".equals(d.gerenciador)) {
            File conf = new File(rf, "etc/pacman.conf");
            if (conf.exists()) {
                String texto = lerTexto(conf);
                if (!texto.contains("DisableSandbox")) {
                    texto = texto.replaceFirst("\\[options\\]",
                        "[options]\nDisableSandbox");
                    escreverTexto(conf, texto);
                }
            }
        }
        String atualizar, instalar, extra = "";
        if ("apk".equals(d.gerenciador)) {
            atualizar = "apk update"; instalar = "apk add nano";
        } else if ("apt".equals(d.gerenciador)) {
            atualizar = "apt update"; instalar = "apt install nano";
        } else if ("pacman".equals(d.gerenciador)) {
            atualizar = "pacman -Syu"; instalar = "pacman -S nano";
            extra = "  echo '  Na primeira vez: pacman-key --init e pacman-key --populate archlinuxarm'\n";
        } else {
            atualizar = "xbps-install -Su"; instalar = "xbps-install -S nano";
        }
        String comum =
            "export PS1='kevin-linux:\\w\\$ '\n" +
            "export LANG=C.UTF-8\n" +
            "alias ll='ls -la'\n" +
            "ajuda() {\n" +
            "  echo 'Comandos uteis:'\n" +
            "  echo '  ls -la            lista arquivos'\n" +
            "  echo '  " + atualizar + "   atualiza a lista de pacotes'\n" +
            "  echo '  " + instalar + "    instala um programa (exemplo: nano)'\n" +
            extra +
            "  echo '  df -h             espaco livre'\n" +
            "  echo '  free -m           memoria'\n" +
            "  echo '  exit              fecha o terminal'\n" +
            "}\n";
        escreverTexto(new File(rf, "root/.profile"),
            comum + "echo 'Kevin Linux (" + d.nome + ") - digite ajuda para ver comandos uteis'\n");
        escreverTexto(new File(rf, "root/.bashrc"), comum);
    }

    String lerTexto(File f) throws IOException {
        InputStream in = new FileInputStream(f);
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return new String(bos.toByteArray(), StandardCharsets.UTF_8);
    }

    @PluginMethod
    public void cancelarDownload(PluginCall call) {
        cancelDownload = true;
        call.resolve(estadoObj());
    }

    @PluginMethod
    public void apagar(PluginCall call) {
        pararTerminalInterno();
        new Thread(new Runnable() {
            public void run() {
                apagarRecursivo(rootfs());
                apagarRecursivo(rootfsNovo());
                apagarRecursivo(rootfsVelho());
                for (Distro d : DISTROS) pacoteFile(d).delete();
                new File(baseDir(), "alpine.tar.gz").delete();
                dlBytes = 0;
                progresso();
            }
        }).start();
        call.resolve(estadoObj());
    }

    String shellAtual() {
        Distro d = distroInstalada();
        if (d != null && "/bin/bash".equals(d.shell) &&
            (new File(rootfs(), "usr/bin/bash").exists() ||
             new File(rootfs(), "bin/bash").exists())) {
            return "/bin/bash";
        }
        return "/bin/sh";
    }

    // ---------- terminal via proot + PTY ----------
    @PluginMethod
    public void iniciarTerminal(PluginCall call) {
        if (!instalado()) { call.reject("O Linux ainda nao foi instalado."); return; }
        if (termFd >= 0) { call.resolve(estadoObj()); return; }
        int cols = call.getInt("cols", 80);
        int rows = call.getInt("rows", 24);
        String nd = nativeDir();
        File rf = rootfs();
        File tmp = new File(getContext().getCacheDir(), "proot-tmp");
        tmp.mkdirs();
        List<String> argv = new ArrayList<String>(Arrays.asList(
            nd + "/libproot.so",
            "--link2symlink",
            "--kill-on-exit",
            "-0",
            "-r", rf.getAbsolutePath(),
            "-b", "/dev",
            "-b", "/proc",
            "-b", "/sys",
            "-w", "/root",
            shellAtual(), "-l"
        ));
        List<String> env = new ArrayList<String>(Arrays.asList(
            "HOME=/root",
            "TERM=xterm-256color",
            "PATH=/usr/local/sbin:/usr/local/bin:/usr/sbin:/usr/bin:/sbin:/bin",
            "LANG=C.UTF-8",
            "SHELL=" + shellAtual(),
            "USER=root",
            "PROOT_LOADER=" + nd + "/libproot-loader.so",
            "PROOT_TMP_DIR=" + tmp.getAbsolutePath(),
            "LD_LIBRARY_PATH=" + nd,
            "TMPDIR=/tmp"
        ));
        int[] pidOut = new int[1];
        int fd = Pty.criar(cols, rows,
            argv.toArray(new String[0]), env.toArray(new String[0]),
            rf.getAbsolutePath(), pidOut);
        if (fd < 0) { call.reject("Nao consegui abrir o terminal."); return; }
        termFd = fd;
        termPid = pidOut[0];
        final int meuFd = fd;
        termReader = new Thread(new Runnable() {
            public void run() {
                byte[] buf = new byte[8192];
                ByteArrayOutputStream acum = new ByteArrayOutputStream();
                while (termFd == meuFd) {
                    int n = Pty.ler(meuFd, buf);
                    if (n <= 0) break;
                    acum.write(buf, 0, n);
                    JSObject o = new JSObject();
                    o.put("dados", Base64.encodeToString(acum.toByteArray(), Base64.NO_WRAP));
                    acum.reset();
                    notifyListeners("saida", o);
                }
                if (termFd == meuFd) {
                    termFd = -1;
                    int pid = termPid;
                    termPid = -1;
                    Pty.fechar(meuFd);
                    if (pid > 0) Pty.matar(pid);
                    JSObject o = new JSObject();
                    o.put("dados", "");
                    notifyListeners("terminalFechou", o);
                }
            }
        }, "kevin-linux-terminal");
        termReader.start();
        call.resolve(estadoObj());
    }

    @PluginMethod
    public void escrever(PluginCall call) {
        String dados = call.getString("dados", "");
        if (termFd >= 0 && dados != null && !dados.isEmpty()) {
            byte[] bytes = Base64.decode(dados, Base64.DEFAULT);
            Pty.escrever(termFd, bytes, bytes.length);
        }
        call.resolve();
    }

    @PluginMethod
    public void redimensionar(PluginCall call) {
        if (termFd >= 0) {
            Pty.redimensionar(termFd, call.getInt("cols", 80), call.getInt("rows", 24));
        }
        call.resolve();
    }

    void pararTerminalInterno() {
        int fd = termFd;
        int pid = termPid;
        termFd = -1;
        termPid = -1;
        if (pid > 0) Pty.matar(pid);
        if (fd >= 0) Pty.fechar(fd);
    }

    @PluginMethod
    public void pararTerminal(PluginCall call) {
        pararTerminalInterno();
        call.resolve(estadoObj());
    }

    // ---------- arquivos do /root (area de trabalho) ----------
    File resolverNoRoot(String caminho) {
        File raiz = new File(rootfs(), "root");
        String limpo = limparCaminho(caminho == null ? "" : caminho);
        if (limpo == null) return null;
        File f = limpo.isEmpty() ? raiz : new File(raiz, limpo);
        try {
            String canonRaiz = raiz.getCanonicalPath();
            String canon = f.getCanonicalPath();
            if (!canon.equals(canonRaiz) && !canon.startsWith(canonRaiz + "/")) return null;
        } catch (IOException e) { return null; }
        return f;
    }

    @PluginMethod
    public void listar(PluginCall call) {
        File dir = resolverNoRoot(call.getString("caminho", ""));
        if (dir == null || !dir.isDirectory()) { call.reject("Pasta nao encontrada."); return; }
        JSArray itens = new JSArray();
        File[] filhos = dir.listFiles();
        if (filhos != null) {
            Arrays.sort(filhos, (a, b) -> {
                if (a.isDirectory() != b.isDirectory()) return a.isDirectory() ? -1 : 1;
                return a.getName().compareToIgnoreCase(b.getName());
            });
            for (File f : filhos) {
                JSObject o = new JSObject();
                o.put("nome", f.getName());
                o.put("pasta", f.isDirectory());
                o.put("tamanho", f.isDirectory() ? 0 : f.length());
                itens.put(o);
            }
        }
        JSObject r = new JSObject();
        r.put("itens", itens);
        call.resolve(r);
    }

    @PluginMethod
    public void lerArquivo(PluginCall call) {
        File f = resolverNoRoot(call.getString("caminho", ""));
        if (f == null || !f.isFile()) { call.reject("Arquivo nao encontrado."); return; }
        if (f.length() > 512 * 1024) { call.reject("Arquivo grande demais para o editor (limite 512 KB)."); return; }
        try {
            InputStream in = new FileInputStream(f);
            ByteArrayOutputStream bos = new ByteArrayOutputStream();
            byte[] buf = new byte[16384];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
            JSObject r = new JSObject();
            r.put("texto", new String(bos.toByteArray(), StandardCharsets.UTF_8));
            call.resolve(r);
        } catch (IOException e) {
            call.reject("Nao consegui ler o arquivo.");
        }
    }

    @PluginMethod
    public void salvarArquivo(PluginCall call) {
        File f = resolverNoRoot(call.getString("caminho", ""));
        String texto = call.getString("texto", "");
        if (f == null || f.getName().isEmpty()) { call.reject("Caminho invalido."); return; }
        try {
            escreverTexto(f, texto == null ? "" : texto);
            call.resolve();
        } catch (IOException e) {
            call.reject("Nao consegui salvar o arquivo.");
        }
    }


    // Monitor do sistema: CPU/memoria/disco/bateria do aparelho.
    @PluginMethod
    public void monitor(PluginCall call) {
        JSObject r = new JSObject();
        try {
            Context ctx = getContext();
            ActivityManager am = (ActivityManager) ctx.getSystemService(Context.ACTIVITY_SERVICE);
            ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
            if (am != null) am.getMemoryInfo(mi);
            r.put("memTotal", mi.totalMem);
            r.put("memLivre", mi.availMem);
            StatFs sf = new StatFs(ctx.getFilesDir().getAbsolutePath());
            r.put("discoTotal", sf.getTotalBytes());
            r.put("discoLivre", sf.getAvailableBytes());
            r.put("nucleos", Runtime.getRuntime().availableProcessors());
            r.put("ligadoMin", SystemClock.elapsedRealtime() / 60000);
            long cpuTotal = 0, cpuIdle = 0;
            try {
                BufferedReader br = new BufferedReader(new FileReader("/proc/stat"));
                String linha = br.readLine();
                br.close();
                if (linha != null && linha.startsWith("cpu ")) {
                    String[] partes = linha.trim().split("\\s+");
                    for (int i = 1; i < partes.length; i++) {
                        long v = Long.parseLong(partes[i]);
                        cpuTotal += v;
                        if (i == 4 || i == 5) cpuIdle += v; // idle + iowait
                    }
                }
            } catch (Exception e) { /* sem /proc/stat: JS mostra medindo */ }
            r.put("cpuTotal", cpuTotal);
            r.put("cpuIdle", cpuIdle);
            int bateria = -1;
            boolean carregando = false;
            try {
                Intent bat = ctx.registerReceiver(null,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
                if (bat != null) {
                    int nivel = bat.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
                    int escala = bat.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                    if (nivel >= 0 && escala > 0) bateria = nivel * 100 / escala;
                    int estado = bat.getIntExtra(BatteryManager.EXTRA_STATUS, -1);
                    carregando = estado == BatteryManager.BATTERY_STATUS_CHARGING
                        || estado == BatteryManager.BATTERY_STATUS_FULL;
                }
            } catch (Exception e) { /* bateria opcional */ }
            r.put("bateria", bateria);
            r.put("carregando", carregando);
            call.resolve(r);
        } catch (Exception e) {
            call.reject("Nao consegui medir o aparelho agora.");
        }
    }


    // ---------- ferramentas do aparelho (6.0) ----------
    static final int REQ_FOTO = 9101;
    static final int REQ_IMPORTAR = 9102;
    PluginCall fotoPendente = null;
    File fotoArquivo = null;
    PluginCall importarPendente = null;
    boolean lanternaLigada = false;
    String cameraLanterna = null;

    @PluginMethod
    public void lanterna(PluginCall call) {
        boolean ligar = call.getBoolean("ligar", false);
        try {
            CameraManager cm = (CameraManager) getContext()
                .getSystemService(Context.CAMERA_SERVICE);
            if (cameraLanterna == null) {
                for (String id : cm.getCameraIdList()) {
                    Boolean temFlash = cm.getCameraCharacteristics(id)
                        .get(CameraCharacteristics.FLASH_INFO_AVAILABLE);
                    if (temFlash != null && temFlash) { cameraLanterna = id; break; }
                }
            }
            if (cameraLanterna == null) {
                call.reject("Este aparelho nao tem lanterna (flash).");
                return;
            }
            cm.setTorchMode(cameraLanterna, ligar);
            lanternaLigada = ligar;
            JSObject r = new JSObject();
            r.put("ligada", lanternaLigada);
            call.resolve(r);
        } catch (Exception e) {
            call.reject("Nao consegui mexer na lanterna. A camera pode estar ocupada.");
        }
    }

    @PluginMethod
    public void tirarFoto(PluginCall call) {
        try {
            File pasta = instalado() ? new File(rootfs(), "root")
                : new File(baseDir(), "fotos");
            pasta.mkdirs();
            String nome = "foto-" + new java.text.SimpleDateFormat(
                "yyyy-MM-dd-HH-mm-ss", java.util.Locale.US)
                .format(new java.util.Date()) + ".jpg";
            fotoArquivo = new File(pasta, nome);
            Uri uri = FileProvider.getUriForFile(getContext(),
                "br.kevin.linux.fileprovider", fotoArquivo);
            Intent intencao = new Intent(MediaStore.ACTION_IMAGE_CAPTURE);
            intencao.putExtra(MediaStore.EXTRA_OUTPUT, uri);
            intencao.addFlags(Intent.FLAG_GRANT_WRITE_URI_PERMISSION
                | Intent.FLAG_GRANT_READ_URI_PERMISSION);
            if (intencao.resolveActivity(getContext().getPackageManager()) == null) {
                call.reject("Nao achei aplicativo de camera neste aparelho.");
                return;
            }
            fotoPendente = call;
            getActivity().startActivityForResult(intencao, REQ_FOTO);
        } catch (Exception e) {
            call.reject("Nao consegui abrir a camera.");
        }
    }

    @PluginMethod
    public void localizacao(PluginCall call) {
        Context ctx = getContext();
        boolean temPermissao = ContextCompat.checkSelfPermission(ctx,
            Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            || ContextCompat.checkSelfPermission(ctx,
            Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED;
        if (!temPermissao) {
            ActivityCompat.requestPermissions(getActivity(),
                new String[]{ Manifest.permission.ACCESS_FINE_LOCATION,
                              Manifest.permission.ACCESS_COARSE_LOCATION }, 9103);
            call.reject("Permita a localizacao na janela que abriu e toque em GPS de novo.");
            return;
        }
        new Thread(new Runnable() {
            public void run() {
                try {
                    LocationManager lm = (LocationManager) ctx
                        .getSystemService(Context.LOCATION_SERVICE);
                    Location melhor = null;
                    for (String provedor : lm.getProviders(true)) {
                        try {
                            Location l = lm.getLastKnownLocation(provedor);
                            if (l != null && (melhor == null
                                    || l.getTime() > melhor.getTime())) melhor = l;
                        } catch (SecurityException e) { /* segue */ }
                    }
                    // Tenta uma leitura nova por ate 12 segundos.
                    final Location[] nova = new Location[1];
                    final Object trava = new Object();
                    LocationListener ouvinte = new LocationListener() {
                        public void onLocationChanged(Location l) {
                            synchronized (trava) { nova[0] = l; trava.notifyAll(); }
                        }
                        public void onStatusChanged(String p, int s, Bundle b) {}
                        public void onProviderEnabled(String p) {}
                        public void onProviderDisabled(String p) {}
                    };
                    String provedor = lm.isProviderEnabled(LocationManager.GPS_PROVIDER)
                        ? LocationManager.GPS_PROVIDER
                        : (lm.isProviderEnabled(LocationManager.NETWORK_PROVIDER)
                            ? LocationManager.NETWORK_PROVIDER : null);
                    if (provedor != null) {
                        getActivity().runOnUiThread(new Runnable() {
                            public void run() {
                                try {
                                    lm.requestLocationUpdates(provedor, 0, 0,
                                        ouvinte, Looper.getMainLooper());
                                } catch (SecurityException e) { /* segue */ }
                            }
                        });
                        synchronized (trava) { trava.wait(12000); }
                        getActivity().runOnUiThread(new Runnable() {
                            public void run() { lm.removeUpdates(ouvinte); }
                        });
                    }
                    Location l = nova[0] != null ? nova[0] : melhor;
                    if (l == null) {
                        call.reject("Nao consegui pegar a localizacao. "
                            + "Ligue o GPS do aparelho e tente de novo, de preferencia ao ar livre.");
                        return;
                    }
                    JSObject r = new JSObject();
                    r.put("latitude", l.getLatitude());
                    r.put("longitude", l.getLongitude());
                    r.put("precisao", l.hasAccuracy() ? l.getAccuracy() : 0);
                    r.put("provedor", l.getProvider() == null ? "" : l.getProvider());
                    call.resolve(r);
                } catch (Exception e) {
                    call.reject("Nao consegui pegar a localizacao agora.");
                }
            }
        }, "kevin-linux-gps").start();
    }

    // Sensores: bussola (vetor de rotacao), nivel (acelerometro) e luz.
    volatile double sensorBussola = -1, sensorFrente = 0, sensorLado = 0, sensorLuz = -1;
    boolean sensoresLigados = false;

    void ligarSensores() {
        if (sensoresLigados) return;
        sensoresLigados = true;
        SensorManager sm = (SensorManager) getContext()
            .getSystemService(Context.SENSOR_SERVICE);
        if (sm == null) return;
        SensorEventListener ouvinte = new SensorEventListener() {
            public void onSensorChanged(SensorEvent ev) {
                if (ev.sensor.getType() == Sensor.TYPE_ROTATION_VECTOR) {
                    float[] matriz = new float[9];
                    float[] orientacao = new float[3];
                    SensorManager.getRotationMatrixFromVector(matriz, ev.values);
                    SensorManager.getOrientation(matriz, orientacao);
                    double graus = Math.toDegrees(orientacao[0]);
                    sensorBussola = (graus + 360) % 360;
                } else if (ev.sensor.getType() == Sensor.TYPE_ACCELEROMETER) {
                    double x = ev.values[0], y = ev.values[1], z = ev.values[2];
                    sensorLado = Math.toDegrees(Math.atan2(x,
                        Math.sqrt(y * y + z * z)));
                    sensorFrente = Math.toDegrees(Math.atan2(y,
                        Math.sqrt(x * x + z * z)));
                } else if (ev.sensor.getType() == Sensor.TYPE_LIGHT) {
                    sensorLuz = ev.values[0];
                }
            }
            public void onAccuracyChanged(Sensor s, int precisao) {}
        };
        Sensor rotacao = sm.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR);
        if (rotacao != null)
            sm.registerListener(ouvinte, rotacao, SensorManager.SENSOR_DELAY_UI);
        Sensor acelerometro = sm.getDefaultSensor(Sensor.TYPE_ACCELEROMETER);
        if (acelerometro != null)
            sm.registerListener(ouvinte, acelerometro, SensorManager.SENSOR_DELAY_UI);
        Sensor luz = sm.getDefaultSensor(Sensor.TYPE_LIGHT);
        if (luz != null)
            sm.registerListener(ouvinte, luz, SensorManager.SENSOR_DELAY_UI);
    }

    @PluginMethod
    public void sensores(PluginCall call) {
        ligarSensores();
        JSObject r = new JSObject();
        r.put("bussola", sensorBussola);
        r.put("inclinacaoFrente", sensorFrente);
        r.put("inclinacaoLado", sensorLado);
        r.put("luz", sensorLuz);
        call.resolve(r);
    }

    @PluginMethod
    public void wifiInfo(PluginCall call) {
        JSObject r = new JSObject();
        r.put("rede", "");
        r.put("sinal", 0);
        r.put("velocidade", 0);
        r.put("ip", "");
        try {
            WifiManager wm = (WifiManager) getContext().getApplicationContext()
                .getSystemService(Context.WIFI_SERVICE);
            if (wm != null) {
                WifiInfo info = wm.getConnectionInfo();
                if (info != null) {
                    String ssid = info.getSSID();
                    if (ssid != null) {
                        ssid = ssid.replace("\"", "");
                        if (!ssid.equals("<unknown ssid>")) r.put("rede", ssid);
                    }
                    r.put("sinal", info.getRssi());
                    r.put("velocidade", info.getLinkSpeed());
                    int ip = info.getIpAddress();
                    if (ip != 0) r.put("ip", (ip & 0xff) + "." + ((ip >> 8) & 0xff)
                        + "." + ((ip >> 16) & 0xff) + "." + ((ip >> 24) & 0xff));
                }
            }
        } catch (Exception e) { /* wifi opcional */ }
        call.resolve(r);
    }

    // ---------- backup e restauracao (6.0) ----------
    @PluginMethod
    public void exportarBackup(PluginCall call) {
        final String config = call.getString("config", "{}");
        new Thread(new Runnable() {
            public void run() {
                try {
                    File destino = new File(getContext().getCacheDir(),
                        "kevin-linux-backup.zip");
                    ZipOutputStream zip = new ZipOutputStream(
                        new FileOutputStream(destino));
                    zip.putNextEntry(new ZipEntry("kevin-config.json"));
                    zip.write((config == null ? "{}" : config)
                        .getBytes(StandardCharsets.UTF_8));
                    zip.closeEntry();
                    int[] contagem = new int[1];
                    File raiz = new File(rootfs(), "root");
                    if (raiz.isDirectory()) ziparPasta(zip, raiz, "root/", contagem);
                    zip.close();
                    Uri uri = FileProvider.getUriForFile(getContext(),
                        "br.kevin.linux.fileprovider", destino);
                    Intent enviar = new Intent(Intent.ACTION_SEND);
                    enviar.setType("application/zip");
                    enviar.putExtra(Intent.EXTRA_STREAM, uri);
                    enviar.putExtra(Intent.EXTRA_SUBJECT, "Backup do Kevin Linux");
                    enviar.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
                    getActivity().startActivity(
                        Intent.createChooser(enviar, "Guardar o backup onde?"));
                    JSObject r = new JSObject();
                    r.put("arquivos", contagem[0]);
                    r.put("bytes", destino.length());
                    call.resolve(r);
                } catch (Exception e) {
                    call.reject("Nao consegui preparar o backup.");
                }
            }
        }, "kevin-linux-backup").start();
    }

    void ziparPasta(ZipOutputStream zip, File pasta, String prefixo, int[] contagem)
            throws IOException {
        File[] filhos = pasta.listFiles();
        if (filhos == null) return;
        byte[] buf = new byte[65536];
        for (File f : filhos) {
            if (ehLink(f)) continue;
            if (f.isDirectory()) {
                ziparPasta(zip, f, prefixo + f.getName() + "/", contagem);
            } else if (f.isFile()) {
                zip.putNextEntry(new ZipEntry(prefixo + f.getName()));
                InputStream in = new FileInputStream(f);
                int n;
                while ((n = in.read(buf)) > 0) zip.write(buf, 0, n);
                in.close();
                zip.closeEntry();
                contagem[0]++;
            }
        }
    }

    @PluginMethod
    public void importarBackup(PluginCall call) {
        Intent abrir = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        abrir.addCategory(Intent.CATEGORY_OPENABLE);
        abrir.setType("*/*");
        importarPendente = call;
        try {
            getActivity().startActivityForResult(abrir, REQ_IMPORTAR);
        } catch (Exception e) {
            importarPendente = null;
            call.reject("Nao consegui abrir o seletor de arquivos.");
        }
    }

    void importarDoUri(final PluginCall call, final Uri uri) {
        new Thread(new Runnable() {
            public void run() {
                try {
                    InputStream bruto = getContext().getContentResolver()
                        .openInputStream(uri);
                    if (bruto == null) throw new IOException("sem arquivo");
                    ZipInputStream zip = new ZipInputStream(
                        new BufferedInputStream(bruto));
                    String config = "";
                    int arquivos = 0;
                    long total = 0;
                    byte[] buf = new byte[65536];
                    ZipEntry entrada;
                    while ((entrada = zip.getNextEntry()) != null) {
                        String nome = entrada.getName().replace('\\', '/');
                        if (entrada.isDirectory()) continue;
                        if (++arquivos > 5000)
                            throw new IOException("backup com arquivos demais");
                        ByteArrayOutputStream bos = null;
                        File destino = null;
                        if (nome.equals("kevin-config.json")) {
                            bos = new ByteArrayOutputStream();
                        } else if (nome.startsWith("root/")) {
                            destino = resolverNoRoot(nome.substring(5));
                            if (destino == null) continue;
                            destino.getParentFile().mkdirs();
                        } else {
                            continue;
                        }
                        java.io.OutputStream out = bos != null ? bos
                            : new FileOutputStream(destino);
                        int n;
                        while ((n = zip.read(buf)) > 0) {
                            total += n;
                            if (total > 512L * 1024 * 1024)
                                throw new IOException("backup grande demais");
                            out.write(buf, 0, n);
                        }
                        out.close();
                        if (bos != null)
                            config = new String(bos.toByteArray(),
                                StandardCharsets.UTF_8);
                    }
                    zip.close();
                    if (arquivos == 0)
                        throw new IOException("esse arquivo nao parece um backup do Kevin Linux");
                    JSObject r = new JSObject();
                    r.put("arquivos", arquivos);
                    r.put("config", config);
                    call.resolve(r);
                } catch (Exception e) {
                    String m = e.getMessage();
                    call.reject(m != null && m.contains("backup")
                        ? "Nao consegui importar: " + m
                        : "Nao consegui importar esse arquivo.");
                }
            }
        }, "kevin-linux-importar").start();
    }

    @Override
    protected void handleOnActivityResult(int requestCode, int resultCode, Intent data) {
        super.handleOnActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_FOTO && fotoPendente != null) {
            PluginCall call = fotoPendente;
            fotoPendente = null;
            if (resultCode != Activity.RESULT_OK) {
                if (fotoArquivo != null && fotoArquivo.length() == 0)
                    fotoArquivo.delete();
                call.reject("Foto cancelada.");
                return;
            }
            try {
                // Algumas cameras ignoram o destino e devolvem miniatura.
                if ((fotoArquivo == null || fotoArquivo.length() == 0)
                        && data != null && data.getExtras() != null
                        && data.getExtras().get("data") instanceof Bitmap) {
                    Bitmap mini = (Bitmap) data.getExtras().get("data");
                    FileOutputStream out = new FileOutputStream(fotoArquivo);
                    mini.compress(Bitmap.CompressFormat.JPEG, 90, out);
                    out.close();
                }
                if (fotoArquivo == null || fotoArquivo.length() == 0) {
                    call.reject("A camera nao entregou a foto.");
                    return;
                }
                JSObject r = new JSObject();
                r.put("nome", fotoArquivo.getName());
                Bitmap foto = BitmapFactory.decodeFile(fotoArquivo.getAbsolutePath());
                if (foto != null) {
                    int maior = Math.max(foto.getWidth(), foto.getHeight());
                    if (maior > 1024) {
                        float escala = 1024f / maior;
                        foto = Bitmap.createScaledBitmap(foto,
                            Math.round(foto.getWidth() * escala),
                            Math.round(foto.getHeight() * escala), true);
                    }
                    ByteArrayOutputStream bos = new ByteArrayOutputStream();
                    foto.compress(Bitmap.CompressFormat.JPEG, 80, bos);
                    r.put("base64", Base64.encodeToString(
                        bos.toByteArray(), Base64.NO_WRAP));
                }
                call.resolve(r);
            } catch (Exception e) {
                call.reject("Nao consegui guardar a foto.");
            }
        } else if (requestCode == REQ_IMPORTAR && importarPendente != null) {
            PluginCall call = importarPendente;
            importarPendente = null;
            if (resultCode != Activity.RESULT_OK || data == null
                    || data.getData() == null) {
                call.reject("Importacao cancelada.");
                return;
            }
            importarDoUri(call, data.getData());
        }
    }

    @Override
    protected void handleOnDestroy() {
        pararTerminalInterno();
        cancelDownload = true;
        super.handleOnDestroy();
    }
}
