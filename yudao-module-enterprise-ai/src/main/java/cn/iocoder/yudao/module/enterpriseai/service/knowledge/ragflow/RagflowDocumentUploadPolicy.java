package cn.iocoder.yudao.module.enterpriseai.service.knowledge.ragflow;

import cn.iocoder.yudao.module.enterpriseai.controller.admin.knowledge.vo.document.AiKnowledgeDocumentUploadPolicyRespVO;
import lombok.Getter;
import lombok.Setter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;
import org.springframework.util.unit.DataSize;
import org.springframework.web.multipart.MultipartFile;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

import static cn.iocoder.yudao.framework.common.exception.util.ServiceExceptionUtil.exception;
import static cn.iocoder.yudao.module.enterpriseai.enums.ErrorCodeConstants.*;

/** Deployment limits and bounded content indicators, not a document parser or malware scanner. */
@Component
@ConfigurationProperties(prefix = "enterprise-ai.ragflow.document")
public class RagflowDocumentUploadPolicy {
    private static final long HARD_MAX = 128L * 1024 * 1024;
    private static final int ZIP_TAIL = 1024 * 1024;
    private static final Map<String,String> TYPES = Map.ofEntries(
            Map.entry("pdf", "application/pdf"), Map.entry("docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document"),
            Map.entry("xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"),
            Map.entry("pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation"),
            Map.entry("txt", "text/plain"), Map.entry("md", "text/markdown"), Map.entry("csv", "text/csv"),
            Map.entry("png", "image/png"), Map.entry("jpeg", "image/jpeg"), Map.entry("jpg", "image/jpeg"),
            Map.entry("gif", "image/gif"), Map.entry("webp", "image/webp"), Map.entry("wav", "audio/wav"),
            Map.entry("mp3", "audio/mpeg"), Map.entry("flac", "audio/flac"), Map.entry("ogg", "audio/ogg"),
            Map.entry("eml", "message/rfc822"));
    @Getter @Setter private List<String> extensions = List.of("pdf", "docx", "xlsx", "pptx", "txt", "md", "csv");
    @Getter @Setter private DataSize maxFileSize = DataSize.ofMegabytes(16);
    @Getter @Setter private DataSize maxBatchSize = DataSize.ofMegabytes(32);
    @Getter @Setter private int maxFiles = 20;
    @Value("${spring.servlet.multipart.max-file-size:1MB}") private String multipartFileSize;
    @Value("${spring.servlet.multipart.max-request-size:10MB}") private String multipartRequestSize;

    public AiKnowledgeDocumentUploadPolicyRespVO effective() {
        if (extensions == null || extensions.isEmpty() || extensions.stream().anyMatch(x -> !TYPES.containsKey(x))
                || maxFileSize == null || maxBatchSize == null || maxFileSize.toBytes() <= 0 || maxBatchSize.toBytes() <= 0
                || maxFiles <= 0 || maxFiles > 100) throw exception(DOCUMENT_FILE_INVALID);
        long batch = Math.min(maxBatchSize.toBytes(), limit(DataSize.parse(multipartRequestSize)));
        long single = Math.min(Math.min(Math.min(maxFileSize.toBytes(), HARD_MAX), limit(DataSize.parse(multipartFileSize))), batch);
        return new AiKnowledgeDocumentUploadPolicyRespVO(extensions.stream().distinct().toList(), single, batch, maxFiles);
    }
    private static long limit(DataSize size) { return size.toBytes() < 0 ? Long.MAX_VALUE : size.toBytes(); }

    public record FileInfo(String name, String extension, String mimeType, long length, String sha256) {}

    public void validateBatch(List<MultipartFile> files) {
        var limits = effective();
        if (files == null || files.isEmpty() || files.size() > limits.maxFiles()) throw exception(DOCUMENT_FILE_INVALID);
        long total = 0;
        for (MultipartFile file : files) {
            if (file == null || file.getSize() < 0 || file.getSize() > limits.maxBatchBytes() - total) throw exception(DOCUMENT_FILE_INVALID);
            total += file.getSize();
        }
    }

    public FileInfo inspect(MultipartFile file) {
        var limits = effective();
        if (file == null) throw exception(DOCUMENT_FILE_INVALID);
        String name = file.getOriginalFilename();
        if (name == null || !name.equals(name.strip()) || name.isBlank() || name.length() > 255 || name.startsWith(".")
                || name.codePoints().anyMatch(c -> Character.isISOControl(c) || Character.getType(c) == Character.FORMAT
                || c == '/' || c == '\\' || c == ':' || c == '"' || c == '<' || c == '>' || c == '|' || c == '*' || c == '?')) {
            throw exception(DOCUMENT_FILE_INVALID);
        }
        int dot = name.lastIndexOf('.');
        if (dot <= 0 || dot == name.length() - 1) throw exception(DOCUMENT_FILE_INVALID);
        String ext = name.substring(dot + 1).toLowerCase(Locale.ROOT);
        if (!limits.extensions().contains(ext) || file.getSize() <= 0 || file.getSize() > limits.maxFileBytes()) throw exception(DOCUMENT_FILE_INVALID);
        String mime = TYPES.get(ext), reported = file.getContentType();
        if (reported != null && !reported.isBlank()) {
            reported = reported.split(";", 2)[0].strip().toLowerCase(Locale.ROOT);
            if (!reported.equals(mime) && !reported.equals("application/octet-stream") && !reported.equals("binary/octet-stream")
                    && !(Set.of("txt", "md", "csv", "eml").contains(ext) && reported.equals("text/plain"))
                    && !(ext.equals("csv") && reported.equals("application/vnd.ms-excel"))) throw exception(DOCUMENT_FILE_INVALID);
        }
        boolean office = Set.of("docx", "xlsx", "pptx").contains(ext);
        byte[] tail = office ? new byte[ZIP_TAIL] : null;
        byte[] head = new byte[8192]; int headSize = 0;
        long size = 0; boolean text = Set.of("txt", "md", "csv", "eml").contains(ext);
        try (InputStream input = file.getInputStream()) {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] buffer = new byte[64 * 1024]; int n;
            while ((n = input.read(buffer)) != -1) {
                if (n == 0) continue;
                if (n > limits.maxFileBytes() - size || n > file.getSize() - size) throw exception(DOCUMENT_FILE_INVALID);
                int copy = Math.min(n, head.length - headSize);
                System.arraycopy(buffer, 0, head, headSize, copy); headSize += copy;
                if (text) for (int i=0; i<n; i++) {
                    int b=buffer[i]&255;
                    if (b < 32 && b != 9 && b != 10 && b != 13 && b != 12 || b == 127) throw exception(DOCUMENT_FILE_INVALID);
                }
                if (office) {
                    int at = (int) (size % ZIP_TAIL), first = Math.min(n, ZIP_TAIL-at);
                    System.arraycopy(buffer, 0, tail, at, first);
                    if (first < n) System.arraycopy(buffer, first, tail, 0, n-first);
                }
                digest.update(buffer, 0, n); size += n;
            }
            if (size != file.getSize() || !signature(ext, head, headSize)
                    || office && !officeDirectory(ext, tail, size)) throw exception(DOCUMENT_FILE_INVALID);
            return new FileInfo(name, ext, mime, size, HexFormat.of().formatHex(digest.digest()));
        } catch (IOException | java.security.NoSuchAlgorithmException ex) { throw exception(DOCUMENT_FILE_INVALID); }
    }

    private static boolean starts(byte[] b, int n, int offset, String prefix) {
        byte[] expected = prefix.getBytes(StandardCharsets.ISO_8859_1);
        if (offset + expected.length > n) return false;
        for (int i=0;i<expected.length;i++) if (b[offset+i] != expected[i]) return false;
        return true;
    }
    public static boolean signature(String ext, byte[] b, int n) {
        return switch(ext) {
            case "pdf" -> starts(b,n,0,"%PDF-");
            case "docx", "xlsx", "pptx" -> starts(b,n,0,"PK\u0003\u0004");
            case "png" -> starts(b,n,0,"\u0089PNG\r\n\u001a\n");
            case "jpg", "jpeg" -> starts(b,n,0,"\u00ff\u00d8\u00ff");
            case "gif" -> starts(b,n,0,"GIF87a") || starts(b,n,0,"GIF89a");
            case "webp" -> starts(b,n,0,"RIFF") && starts(b,n,8,"WEBP");
            case "wav" -> starts(b,n,0,"RIFF") && starts(b,n,8,"WAVE");
            case "mp3" -> starts(b,n,0,"ID3") || n>=2 && (b[0]&255)==255 && (b[1]&224)==224;
            case "flac" -> starts(b,n,0,"fLaC");
            case "ogg" -> starts(b,n,0,"OggS");
            case "txt", "md", "csv", "eml" -> !starts(b,n,0,"MZ") && !starts(b,n,0,"#!") && !starts(b,n,0,"%PDF-");
            default -> false;
        };
    }

    /** Inspect bounded ZIP central-directory names only; never inflate entries or parse XML. Fail closed for ZIP64/oversized directories. */
    private static boolean officeDirectory(String extension, byte[] ring, long size) {
        int n=(int)Math.min(size, ZIP_TAIL), offset=(int)((size-n)%ZIP_TAIL);
        byte[] b=new byte[n]; int first=Math.min(n, ZIP_TAIL-offset);
        System.arraycopy(ring,offset,b,0,first); if(first<n) System.arraycopy(ring,0,b,first,n-first);
        int e=n-22;
        while(e>=Math.max(0,n-65557) && !(u32(b,e)==0x06054b50L && e+22+u16(b,e+20)==n)) e--;
        if(e<Math.max(0,n-65557) || u16(b,e+4)!=0 || u16(b,e+6)!=0) return false;
        int entries=u16(b,e+10); long length=u32(b,e+12), start=u32(b,e+16)-(size-n);
        if(entries==0 || entries==65535 || u16(b,e+8)!=entries || start<0 || start+length!=e) return false;
        int at=(int)start; boolean types=false, main=false;
        String required=switch(extension){case "docx"->"word/document.xml"; case "xlsx"->"xl/workbook.xml"; default->"ppt/presentation.xml";};
        for(int i=0;i<entries;i++) {
            if(at<0 || at>e-46 || u32(b,at)!=0x02014b50L || (u16(b,at+8)&1)!=0) return false;
            int nl=u16(b,at+28), extra=u16(b,at+30), comment=u16(b,at+32);
            if(nl<=0 || at+46L+nl+extra+comment>e) return false;
            String name=new String(b,at+46,nl,StandardCharsets.UTF_8).toLowerCase(Locale.ROOT);
            if(name.contains("vbaproject") || name.contains("vbadata") || name.contains("/activex/") || name.contains("../")
                    || name.startsWith("/") || name.contains("\\") || name.indexOf(0)>=0) return false;
            types |= name.equals("[content_types].xml"); main |= name.equals(required);
            at+=46+nl+extra+comment;
        }
        return at==e && types && main;
    }
    private static int u16(byte[] b,int i) { return (b[i]&255)|((b[i+1]&255)<<8); }
    private static long u32(byte[] b,int i) { return (long)u16(b,i)|((long)u16(b,i+2)<<16); }
}
