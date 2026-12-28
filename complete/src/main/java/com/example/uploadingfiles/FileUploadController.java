package com.example.uploadingfiles;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.List;

import com.example.uploadingfiles.storage.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.Resource;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class FileUploadController {

  private final StorageService storageService;

  @Autowired
  public FileUploadController(StorageService storageService) {
    this.storageService = storageService;
  }

  @GetMapping("/")
  public String listUploadedFiles(Model model) {
    model.addAttribute("files", storageService.listFileInfos(""));
    return "uploadForm";
  }

  @GetMapping("/files/{filename:.+}")
  @ResponseBody
  public ResponseEntity<Resource> serveFile(@PathVariable String filename) {

    Resource file = storageService.loadAsResource(filename);

    if (file == null)
      return ResponseEntity.notFound().build();

    String disposition = ContentDisposition.attachment()
        .filename(file.getFilename(), StandardCharsets.UTF_8)
        .build()
        .toString();

    return ResponseEntity.ok()
        .header(HttpHeaders.CONTENT_DISPOSITION, disposition)
        .body(file);
  }

  @PostMapping("/")
  public String handleFileUpload(@RequestParam("file") List<MultipartFile> files,
      RedirectAttributes redirectAttributes) {
    int i=0;
    int a=0;
    List<String> list=new ArrayList<>();
    for (MultipartFile file : files) {
        try {
          storageService.store(file);
          i++;
        } catch (StorageFileAlreadyExistsException
                 | StorageFileProhibitUploadException
                 | StorageException e) {
          a++;
          list.add(file.getOriginalFilename()+e.getMessage());
        }
    }
    redirectAttributes.addFlashAttribute("message",
        "You successfully uploaded " + i + "file And Failed" + a + "file");
    redirectAttributes.addFlashAttribute("failures", list);
    return "redirect:/";
  }

  @DeleteMapping("/delete")
  public String deleteFile(@RequestParam("filename")String filename,RedirectAttributes redirectAttributes){
    storageService.delete(filename);
    redirectAttributes.addFlashAttribute("message", "文件删除成功");
    return "redirect:/";
  }

  @GetMapping("/select")
  public String selectFile(@RequestParam("filename")String filename,Model model){
    model.addAttribute("files", storageService.listFileInfos(filename));
    return "uploadForm";
  }

  @ExceptionHandler(StorageFileNotFoundException.class)
  public ResponseEntity<?> handleStorageFileNotFound(StorageFileNotFoundException exc) {
    return ResponseEntity.notFound().build();
  }

  @ExceptionHandler(StorageFileAlreadyExistsException.class)
  public String handleStorageFileAlreadyExists(
          RedirectAttributes redirectAttributes) {

    redirectAttributes.addFlashAttribute(
            "message", "文件已存在，请重命名后再上传。");

    return "redirect:/";
  }

  @ExceptionHandler(StorageFileProhibitUploadException.class)
  public String handleStorageFileProhibitUpload(
          RedirectAttributes redirectAttributes) {

    redirectAttributes.addFlashAttribute(
            "message", "不支持该文件类型，请重新选择文件。");

    return "redirect:/";
  }
  @ExceptionHandler(StorageFileDeletionFailedException.class)
  public String handleStorageFileDeletionFailed(
          RedirectAttributes redirectAttributes) {

    redirectAttributes.addFlashAttribute(
            "message", "文件不存在或已被删除");

    return "redirect:/";
  }
}
