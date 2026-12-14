/*
 * vertigo - application development platform
 *
 * Copyright (C) 2013-2026, Vertigo.io, team@vertigo.io
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.vertigo.core.util;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import io.vertigo.core.lang.TempFile;

/**
 * Test of the file manipulation utility.
 *
 * @author skerdudou
 */
public final class FileUtilTest {

	@Test
	public void testCheckUserPath() {
		Assertions.assertDoesNotThrow(() -> FileUtil.checkUserPath("test.txt"));
		Assertions.assertDoesNotThrow(() -> FileUtil.checkUserPath("/test.txt"));
		Assertions.assertDoesNotThrow(() -> FileUtil.checkUserPath("./test.txt"));
		Assertions.assertDoesNotThrow(() -> FileUtil.checkUserPath("my/long/test.txt"));

		Assertions.assertThrows(IllegalStateException.class, () -> FileUtil.checkUserPath("../test.txt"));
		Assertions.assertThrows(IllegalStateException.class, () -> FileUtil.checkUserPath("test/../../secret.txt"));
		Assertions.assertThrows(IllegalStateException.class, () -> FileUtil.checkUserPath("test.txt\0secret.txt"));
		Assertions.assertThrows(IllegalStateException.class, () -> FileUtil.checkUserPath("../test.txt\0"));
	}

	@Test
	public void testCheckUserFileName() {
		Assertions.assertTrue(FileUtil.isUserFileName("test.txt"));
		Assertions.assertTrue(FileUtil.isUserFileName("my test..v2.txt"));
		Assertions.assertDoesNotThrow(() -> FileUtil.checkUserFileName("test.txt"));

		Assertions.assertFalse(FileUtil.isUserFileName(""));
		Assertions.assertFalse(FileUtil.isUserFileName("."));
		Assertions.assertFalse(FileUtil.isUserFileName(".."));
		Assertions.assertFalse(FileUtil.isUserFileName(".hidden"));
		Assertions.assertFalse(FileUtil.isUserFileName("my/test.txt"));
		Assertions.assertFalse(FileUtil.isUserFileName("my\\test.txt"));
		Assertions.assertFalse(FileUtil.isUserFileName("c:test.txt"));
		Assertions.assertFalse(FileUtil.isUserFileName("test.txt:stream"));
		Assertions.assertFalse(FileUtil.isUserFileName("test.txt\0.pdf"));
		Assertions.assertThrows(IllegalStateException.class, () -> FileUtil.checkUserFileName(".hidden"));
		Assertions.assertThrows(IllegalStateException.class, () -> FileUtil.checkUserFileName(""));
	}

	@Test
	public void testCopy() throws IOException {
		final File file = TempFile.of("fileUtilJunit", ".tmp");
		try {
			FileUtil.copy(new ByteArrayInputStream("content".getBytes(StandardCharsets.UTF_8)), file);
			Assertions.assertEquals("content", Files.readString(file.toPath(), StandardCharsets.UTF_8));
			FileUtil.copy(new ByteArrayInputStream("other".getBytes(StandardCharsets.UTF_8)), file);
			Assertions.assertEquals("other", Files.readString(file.toPath(), StandardCharsets.UTF_8));
		} finally {
			Files.deleteIfExists(file.toPath());
		}
	}

	@Test
	public void testCopyFailingStream() throws IOException {
		final IOException readException = new IOException("Stream closed");
		final InputStream failingStream = new InputStream() {
			@Override
			public int read() throws IOException {
				throw readException;
			}
		};
		final File file = TempFile.of("fileUtilJunit", ".tmp");
		try {
			final IOException thrown = Assertions.assertThrows(IOException.class, () -> FileUtil.copy(failingStream, file));
			Assertions.assertSame(readException, thrown);
			Assertions.assertFalse(file.exists());
		} finally {
			Files.deleteIfExists(file.toPath());
		}
	}

	@Test
	public void testCopyRuntimeFailingStream() throws IOException {
		final IllegalStateException readException = new IllegalStateException("Stream not readable");
		final InputStream failingStream = new InputStream() {
			@Override
			public int read() {
				throw readException;
			}
		};
		final File file = TempFile.of("fileUtilJunit", ".tmp");
		try {
			final IllegalStateException thrown = Assertions.assertThrows(IllegalStateException.class, () -> FileUtil.copy(failingStream, file));
			Assertions.assertSame(readException, thrown);
			Assertions.assertFalse(file.exists());
		} finally {
			Files.deleteIfExists(file.toPath());
		}
	}

	@Test
	public void testCopyNullStream() throws IOException {
		final File file = TempFile.of("fileUtilJunit", ".tmp");
		try {
			Files.writeString(file.toPath(), "content", StandardCharsets.UTF_8);
			Assertions.assertThrows(NullPointerException.class, () -> FileUtil.copy(null, file));
			Assertions.assertEquals("content", Files.readString(file.toPath(), StandardCharsets.UTF_8));
		} finally {
			Files.deleteIfExists(file.toPath());
		}
	}

	@Test
	public void testCopyNullFile() throws IOException {
		final InputStream in = new ByteArrayInputStream("content".getBytes(StandardCharsets.UTF_8));
		Assertions.assertThrows(NullPointerException.class, () -> FileUtil.copy(in, null));
		//the stream is not read
		Assertions.assertEquals("content", new String(in.readAllBytes(), StandardCharsets.UTF_8));
	}

}
