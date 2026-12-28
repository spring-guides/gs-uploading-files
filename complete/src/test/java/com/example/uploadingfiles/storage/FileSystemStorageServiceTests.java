/*
 * Copyright 2016-2017 the original author or authors.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package com.example.uploadingfiles.storage;

import java.nio.file.Files;
import java.nio.file.Paths;
import java.nio.file.attribute.FileTime;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Random;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.condition.EnabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.junit.jupiter.api.Assertions.assertTrue;

public class FileSystemStorageServiceTests {

  private StorageProperties properties = new StorageProperties();

  private FileSystemStorageService service;

  @BeforeEach
  public void init() {
    properties.setLocation("target/files/" + Math.abs(new Random().nextLong()));
    service = new FileSystemStorageService(properties);
    service.init();
  }

    @Test
    public void emptyUploadLocation() {
        service = null;
        properties.setLocation("");
        assertThrows(StorageException.class, () -> {
            service = new FileSystemStorageService(properties);
    });
    }

  @Test
  public void loadNonExistent() {
    assertThat(service.load("foo.txt")).doesNotExist();
  }

  @Test
  public void saveAndLoad() {
    service.store(new MockMultipartFile("foo", "foo.txt", MediaType.TEXT_PLAIN_VALUE,
        "Hello, World".getBytes()));
    assertThat(service.load("foo.txt")).exists();
  }

  @Test
  public void saveRelativePathNotPermitted() {
    assertThrows(StorageException.class, () -> {
      service.store(new MockMultipartFile("foo", "../foo.txt",
          MediaType.TEXT_PLAIN_VALUE, "Hello, World".getBytes()));
    });
  }

  @Test
  public void saveAbsolutePathNotPermitted() {
    assertThrows(StorageException.class, () -> {
      service.store(new MockMultipartFile("foo", "/etc/passwd",
          MediaType.TEXT_PLAIN_VALUE, "Hello, World".getBytes()));
    });
  }

  @Test
  @EnabledOnOs({OS.LINUX})
  public void saveAbsolutePathInFilenamePermitted() {
    //Unix file systems (e.g. ext4) allows backslash '\' in file names.
    String fileName = "\\etc\\passwd.txt";
    service.store(new MockMultipartFile(fileName, fileName,
        MediaType.TEXT_PLAIN_VALUE, "Hello, World".getBytes()));
    assertTrue(Files.exists(
        Paths.get(properties.getLocation()).resolve(Paths.get(fileName))));
  }

  @Test
  public void savePermitted() {
    service.store(new MockMultipartFile("foo", "bar/../foo.txt",
        MediaType.TEXT_PLAIN_VALUE, "Hello, World".getBytes()));
  }

  @Test
  public void listFileInfosReturnsSizeAndUploadTime() throws Exception {
    service.store(new MockMultipartFile("foo", "report.txt",
        MediaType.TEXT_PLAIN_VALUE, "12345".getBytes()));
    LocalDateTime uploadTime = LocalDateTime.of(2026, 12, 28, 13, 4, 5);
    Files.setLastModifiedTime(service.load("report.txt"),
        FileTime.from(uploadTime.atZone(ZoneId.systemDefault()).toInstant()));

    List<FileInfo> files = service.listFileInfos("");

    assertThat(files).hasSize(1);
    assertThat(files.get(0).getFilename()).isEqualTo("report.txt");
    assertThat(files.get(0).getFileSize()).isEqualTo("5 B");
    assertThat(files.get(0).getUploadTime()).isEqualTo("2026-12-28 13:04:05");
  }

  @Test
  public void listFileInfosSupportsCaseInsensitiveSearch() throws Exception {
    service.store(new MockMultipartFile("foo", "Report-2026.txt",
        MediaType.TEXT_PLAIN_VALUE, "a".repeat(2048).getBytes()));
    service.store(new MockMultipartFile("foo", "other.txt",
        MediaType.TEXT_PLAIN_VALUE, "other".getBytes()));
    Files.setLastModifiedTime(service.load("Report-2026.txt"),
        FileTime.from(LocalDateTime.of(2026, 12, 28, 14, 5, 6)
            .atZone(ZoneId.systemDefault()).toInstant()));

    List<FileInfo> all = service.listFileInfos("");
    List<FileInfo> searchResult = service.listFileInfos("report");
    List<FileInfo> upperCaseSearchResult = service.listFileInfos("REPORT");
    List<FileInfo> missingResult = service.listFileInfos("not-found");

    assertThat(all).extracting(FileInfo::getFilename)
        .containsExactlyInAnyOrder("Report-2026.txt", "other.txt");
    assertThat(searchResult).hasSize(1);
    assertThat(upperCaseSearchResult).hasSize(1);
    assertThat(searchResult.get(0).getFilename()).isEqualTo("Report-2026.txt");
    assertThat(searchResult.get(0).getFileSize()).isEqualTo("2.00 KB");
    assertThat(searchResult.get(0).getUploadTime()).isEqualTo("2026-12-28 14:05:06");
    assertThat(missingResult).isEmpty();
  }

  @Test
  public void fileInfoRemainsAfterServiceIsRecreated() throws Exception {
    service.store(new MockMultipartFile("foo", "persistent.txt",
        MediaType.TEXT_PLAIN_VALUE, "persistent content".getBytes()));
    Files.setLastModifiedTime(service.load("persistent.txt"),
        FileTime.from(LocalDateTime.of(2026, 12, 28, 15, 6, 7)
            .atZone(ZoneId.systemDefault()).toInstant()));
    FileInfo beforeRestart = service.listFileInfos("").get(0);

    FileSystemStorageService restartedService = new FileSystemStorageService(properties);
    restartedService.init();
    List<FileInfo> afterRestart = restartedService.listFileInfos("");

    assertThat(afterRestart).hasSize(1);
    assertThat(afterRestart.get(0).getFilename()).isEqualTo(beforeRestart.getFilename());
    assertThat(afterRestart.get(0).getFileSize()).isEqualTo(beforeRestart.getFileSize());
    assertThat(afterRestart.get(0).getUploadTime()).isEqualTo(beforeRestart.getUploadTime());
    assertThat(afterRestart.get(0).getFileSize()).isEqualTo("18 B");
    assertThat(afterRestart.get(0).getUploadTime()).isEqualTo("2026-12-28 15:06:07");
  }

}
