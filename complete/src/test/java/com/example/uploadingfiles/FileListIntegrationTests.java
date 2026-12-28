package com.example.uploadingfiles;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.time.ZoneId;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.HttpHeaders;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.util.FileSystemUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
public class FileListIntegrationTests {

  @TempDir
  static Path storageLocation;

  @Autowired
  private MockMvc mvc;

  @DynamicPropertySource
  static void storageProperties(DynamicPropertyRegistry registry) {
    registry.add("storage.location", () -> storageLocation.toString());
  }

  @BeforeEach
  public void cleanStorage() throws Exception {
    FileSystemUtils.deleteRecursively(storageLocation);
    Files.createDirectories(storageLocation);
  }

  @Test
  public void shouldDisplayFileDetailsAndKeepAllOperations() throws Exception {
    byte[] reportContent = "a".repeat(1536).getBytes(StandardCharsets.UTF_8);
    MockMultipartFile report = new MockMultipartFile(
        "file", "report-2026.txt", "text/plain", reportContent);
    MockMultipartFile other = new MockMultipartFile(
        "file", "other.txt", "text/plain", "other".getBytes(StandardCharsets.UTF_8));

    mvc.perform(multipart("/").file(report))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    mvc.perform(multipart("/").file(other))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));
    assertThat(storageLocation.resolve("report-2026.txt")).exists();
    assertThat(storageLocation.resolve("other.txt")).exists();

    Files.setLastModifiedTime(storageLocation.resolve("report-2026.txt"),
        FileTime.from(LocalDateTime.of(2026, 12, 28, 9, 8, 7)
            .atZone(ZoneId.systemDefault()).toInstant()));

    mvc.perform(get("/"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("<th>文件名</th>")))
        .andExpect(content().string(containsString("<th>文件大小</th>")))
        .andExpect(content().string(containsString("<th>上传时间</th>")))
        .andExpect(content().string(containsString("report-2026.txt")))
        .andExpect(content().string(containsString("1.50 KB")))
        .andExpect(content().string(containsString("2026-12-28 09:08:07")))
        .andExpect(content().string(containsString("other.txt")));

    mvc.perform(get("/select").param("filename", "REPORT"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("report-2026.txt")))
        .andExpect(content().string(containsString("1.50 KB")))
        .andExpect(content().string(containsString("2026-12-28 09:08:07")))
        .andExpect(content().string(not(containsString("other.txt"))));

    mvc.perform(get("/files/{filename}", "report-2026.txt"))
        .andExpect(status().isOk())
        .andExpect(header().string(HttpHeaders.CONTENT_DISPOSITION,
            containsString("report-2026.txt")))
        .andExpect(content().bytes(reportContent));

    mvc.perform(delete("/delete").param("filename", "report-2026.txt"))
        .andExpect(status().is3xxRedirection())
        .andExpect(redirectedUrl("/"));
    assertThat(storageLocation.resolve("report-2026.txt")).doesNotExist();
    assertThat(storageLocation.resolve("other.txt")).exists();

    mvc.perform(get("/"))
        .andExpect(status().isOk())
        .andExpect(content().string(not(containsString("report-2026.txt"))))
        .andExpect(content().string(containsString("other.txt")));
    mvc.perform(get("/select").param("filename", "report"))
        .andExpect(status().isOk())
        .andExpect(content().string(not(containsString("report-2026.txt"))))
        .andExpect(content().string(containsString("暂无文件")));
    mvc.perform(get("/files/{filename}", "report-2026.txt"))
        .andExpect(status().isNotFound());
  }
}
