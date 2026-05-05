package armmel.MyTel;

import android.content.Context;
import java.io.*;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.*;

public class Server extends NanoHTTPD {

  private File rootDir;
  private Context service;

  public Server(Context service, int port, File rootDir) {
    super(port);
    this.rootDir = rootDir;
    this.service = service;
    // start(SOCKET_READ_TIMEOUT, false);
  }

  @Override
  public Response serve(IHTTPSession session) {
    try {
      String uri = session.getUri();

      // 📂 HOME → list files + upload form
      if ("/".equals(uri)) {
        return serveHtml("index.html");
      }
      if (uri.equals("/list")) return handleList();
      // 📤 UPLOAD
      if ("/upload".equals(uri) && Method.POST.equals(session.getMethod())) {
        return handleUpload(session);
      }

      // 📥 DOWNLOAD
      if ("/download".equals(uri)) {
        return handleDownload(session);
      }
      if ("/delete".equals(uri)) {
        return handleDelete(session);
      }
      return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "Not Found");

    } catch (Exception e) {
      return newFixedLengthResponse("Error: " + e.getMessage());
    }
  }

  private Response serveHtml(String fileName) {
    try {
      InputStream is = service.getAssets().open(fileName);
      return newChunkedResponse(Response.Status.OK, "text/html", is);
    } catch (IOException e) {
      return newFixedLengthResponse("Error loading page");
    }
  }

  private Response handleList() {
    File[] files = rootDir.listFiles();

    StringBuilder json = new StringBuilder("[");
    if (files != null) {
      for (int i = 0; i < files.length; i++) {
        json.append("{\"name\":\"").append(files[i].getName()).append("\"}");

        if (i < files.length - 1) json.append(",");
      }
    }
    json.append("]");

    return newFixedLengthResponse(Response.Status.OK, "application/json", json.toString());
  }

  private Response handleDelete(IHTTPSession session) throws IOException {
    String name = session.getParms().get("name");

    // basic validation
    if (name == null || name.contains("..") || name.contains("/") || name.contains("\\")) {
      return newFixedLengthResponse(Response.Status.BAD_REQUEST, "text/plain", "Invalid file name");
    }

    File file = new File(rootDir, name);
    if (!file.getCanonicalPath().startsWith(rootDir.getCanonicalPath())) {
      return newFixedLengthResponse("Invalid path");
    }
    if (!file.exists()) {
      return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "File not found");
    }

    if (file.isDirectory()) {
      return newFixedLengthResponse(
          Response.Status.BAD_REQUEST, "text/plain", "Cannot delete directory");
    }

    boolean deleted = file.delete();

    if (deleted) {
      return newFixedLengthResponse("OK");
    } else {
      return newFixedLengthResponse(Response.Status.INTERNAL_ERROR, "text/plain", "Delete failed");
    }
  }

  private Response handleUpload(IHTTPSession session) {
    try {
      Map<String, String> files = new HashMap<>();
      session.parseBody(files);

      String tmpPath = files.get("file");
      if (tmpPath == null) {
        return newFixedLengthResponse("No file");
      }

      File tmp = new File(tmpPath);

      // ✅ extract filename

      String fileName = session.getParms().get("filename");

      if (fileName == null || fileName.isEmpty()) {
        fileName = "upload_" + System.currentTimeMillis();
      }

      fileName = fileName.replaceAll("[\\\\/\\r\\n\"]", "_");

      File dest = new File(rootDir, fileName);

      Files.copy(tmp.toPath(), dest.toPath(), StandardCopyOption.REPLACE_EXISTING);

      return newFixedLengthResponse("OK");

    } catch (Exception e) {
      e.printStackTrace();
      return newFixedLengthResponse("Upload failed");
    }
  }

  private Response handleDownload(IHTTPSession session) throws FileNotFoundException, IOException {

    String name = session.getParms().get("name");
    String safeName = name.replaceAll("[\\\\/\\r\\n\"]", "_");
    if (name == null || name.contains("..")) {
      return newFixedLengthResponse("Invalid file");
    }

    File file = new File(rootDir, name);

    if (!file.exists()) {
      return newFixedLengthResponse(Response.Status.NOT_FOUND, "text/plain", "File not found");
    }

    long fileLen = file.length();

    String range = session.getHeaders().get("range");

    if (range != null && range.startsWith("bytes=")) {

      long start = Long.parseLong(range.substring(6).split("-")[0]);
      long end = fileLen - 1;

      if (start >= fileLen) {
        return newFixedLengthResponse(Response.Status.RANGE_NOT_SATISFIABLE, "text/plain", "");
      }

      FileInputStream fis = new FileInputStream(file);
      fis.skip(start);

      Response res =
          newChunkedResponse(Response.Status.PARTIAL_CONTENT, "application/octet-stream", fis);

      res.addHeader("Content-Length", String.valueOf(end - start + 1));
      res.addHeader("Content-Range", "bytes " + start + "-" + end + "/" + fileLen);
      res.addHeader("Accept-Ranges", "bytes");
      res.addHeader("Content-Disposition", "attachment; filename=\"" + safeName + "\"");
      return res;
    }

    // Normal full download
    FileInputStream fis = new FileInputStream(file);

    Response res = newChunkedResponse(Response.Status.OK, "application/octet-stream", fis);

    res.addHeader("Content-Length", String.valueOf(fileLen));
    res.addHeader("Accept-Ranges", "bytes");
    res.addHeader("Content-Disposition", "attachment; filename=\"" + safeName + "\"");
    return res;
  }
}
