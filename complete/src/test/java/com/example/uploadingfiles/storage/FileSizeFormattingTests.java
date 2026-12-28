package com.example.uploadingfiles.storage;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.assertj.core.api.Assertions.assertThat;

public class FileSizeFormattingTests {

  @ParameterizedTest
  @CsvSource({
      "0, 0 B",
      "1023, 1023 B",
      "1024, 1.00 KB",
      "1536, 1.50 KB",
      "1048575, 1.00 MB",
      "1048576, 1.00 MB",
      "1610612736, 1.50 GB",
      "1099511627776, 1.00 TB",
      "1125899906842624, 1.00 PB",
      "1152921504606846976, 1.00 EB"
  })
  public void formatsSizeWithAutomaticUnit(long bytes, String expected) {
    assertThat(FileSystemStorageService.formatSize(bytes)).isEqualTo(expected);
  }
}
