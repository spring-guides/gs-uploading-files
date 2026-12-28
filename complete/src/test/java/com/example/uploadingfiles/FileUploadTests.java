package com.example.uploadingfiles;

import java.util.List;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.BDDMockito.given;
import static org.mockito.BDDMockito.then;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.model;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.example.uploadingfiles.storage.StorageFileNotFoundException;
import com.example.uploadingfiles.storage.StorageService;
import com.example.uploadingfiles.storage.FileInfo;

@SpringBootTest
@AutoConfigureMockMvc
public class FileUploadTests {

  @Autowired
  private MockMvc mvc;

  @MockitoBean
  private StorageService storageService;

  @Test
  public void shouldListAllFiles() throws Exception {
    List<FileInfo> files = List.of(
        new FileInfo("first.txt", "1.00 KB", "2026-12-28 13:00:01"),
        new FileInfo("second.txt", "2.50 MB", "2026-12-28 13:00:02"));
    given(this.storageService.listFileInfos("")).willReturn(files);

    this.mvc.perform(get("/")).andExpect(status().isOk())
        .andExpect(model().attribute("files", files));
  }

  @Test
  public void shouldSearchFilesWithKeyword() throws Exception {
    List<FileInfo> files = List.of(
        new FileInfo("report.pdf", "12.00 KB", "2026-12-28 13:00:03"));
    given(this.storageService.listFileInfos("report")).willReturn(files);

    this.mvc.perform(get("/select").param("filename", "report"))
        .andExpect(status().isOk())
        .andExpect(model().attribute("files", files));
  }

  @Test
  public void shouldSaveUploadedFile() throws Exception {
    MockMultipartFile multipartFile = new MockMultipartFile("file", "test.txt",
        "text/plain", "Spring Framework".getBytes());
    this.mvc.perform(multipart("/").file(multipartFile))
        .andExpect(status().isFound())
        .andExpect(header().string("Location", "/"));

    then(this.storageService).should().store(multipartFile);
  }

  @SuppressWarnings("unchecked")
  @Test
  public void should404WhenMissingFile() throws Exception {
    given(this.storageService.loadAsResource("test.txt"))
        .willThrow(StorageFileNotFoundException.class);

    this.mvc.perform(get("/files/test.txt")).andExpect(status().isNotFound());
  }

}
