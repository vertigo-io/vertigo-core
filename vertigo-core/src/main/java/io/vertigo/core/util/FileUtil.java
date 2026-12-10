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

import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.WrappedException;

/**
 * Reads files from a URL, and checks or cleans the paths and the file names that users send.
 *
 * @author pchretien
 */
public final class FileUtil {

	private static final String USER_CHECK_ERROR_MSG = "User try to use illegal fileName";

	private static final String USER_HOME = "user.home";
	private static final String USER_DIR = "user.dir";
	private static final String USER_HOME_PATH = System.getProperty(USER_HOME).replace('\\', '/');
	private static final String USER_DIR_PATH = System.getProperty(USER_DIR).replace('\\', '/');

	private static final String JAVA_IO_TMPDIR = "java.io.tmpdir";
	private static final String JAVA_IO_TMPDIR_PATH = System.getProperty(JAVA_IO_TMPDIR).replace('\\', '/');

	private static final String KEY_USER_HOME = "\\$\\{" + USER_HOME + "\\}";
	private static final String KEY_USER_DIR = "\\$\\{" + USER_DIR + "\\}";
	private static final String KEY_JAVA_IO_TMPDIR = "\\$\\{" + JAVA_IO_TMPDIR + "\\}";

	private static final Pattern PATTERN_USER_HOME = Pattern.compile(KEY_USER_HOME);
	private static final Pattern PATTERN_USER_DIR = Pattern.compile(KEY_USER_DIR);
	private static final Pattern PATTERN_JAVA_IO_TMPDIR = Pattern.compile(KEY_JAVA_IO_TMPDIR);

	private static final Pattern FILENAME_EXCLUSIONS_PATTERN;

	static {
		final String[] exclusions = {
				// escape each character for the regex
				"\\\\", "\\/", "\\:", "\\*", "\\?", "\\\"", "\\<", "\\>", "\\|", "\\{", "\\}"
		};
		final String regex = Arrays.stream(exclusions)
				.collect(Collectors.joining("|"));
		FILENAME_EXCLUSIONS_PATTERN = Pattern.compile(regex);
	}

	private FileUtil() {
		//nothing
	}

	/**
	 * Gives the Path of the URL to fileProcessor, and returns its result.
	 * For a jar URL, the Path is valid only during the call.
	 * Throws a WrappedException when the URL is not valid, or when an I/O error occurs.
	 */
	public static <R extends Object> R doOnFile(final URL url, final Function<Path, R> fileProcessor) {
		Assertion.check()
				.isNotNull(url)
				.isNotNull(fileProcessor);
		//---
		try {
			final var uri = url.toURI();
			if ("jar".equalsIgnoreCase(uri.getScheme())) {
				try (final FileSystem _ = FileSystems.newFileSystem(uri, Map.of())) { // Paths.get works on a jar URI only when the jar file system is open
					return fileProcessor.apply(Paths.get(uri));
				}
			}
			return fileProcessor.apply(Paths.get(uri));
		} catch (final IOException | URISyntaxException e) {
			throw WrappedException.wrap(e, "Error when reading file : '{0}'", url);
		}
	}

	/**
	 * Reads the file as UTF-8 text. The lines are joined with \r\n, with no line break at the end.
	 */
	public static String read(final URL url) {
		Assertion.check().isNotNull(url);
		//---
		return doOnFile(url, path -> {
			try {
				return doRead(path);
			} catch (final IOException e) {
				throw WrappedException.wrap(e, "Error when reading file : '{0}'", url);
			}
		});

	}

	private static String doRead(final Path path) throws IOException {
		final List<String> lines = Files.readAllLines(path, StandardCharsets.UTF_8);
		return String.join("\r\n", lines);
	}

	/**
	 * @return the size in bytes
	 */
	public static long getFileSize(final URL url) {
		Assertion.check().isNotNull(url);
		//---
		return doOnFile(url, path -> {
			try {
				return Files.size(path);
			} catch (final IOException e) {
				throw WrappedException.wrap(e, "Error when reading file : '{0}'", url);
			}
		});
	}

	/**
	 * Replaces the file when it exists. The method does not close the stream.
	 *
	 * @throws IOException when the read or the write fails
	 */
	public static void copy(final InputStream in, final File file) throws IOException {
		Assertion.check()
				.isNotNull(in)
				.isNotNull(file);
		//---
		Files.copy(in, file.toPath(), StandardCopyOption.REPLACE_EXISTING);
	}

	/**
	 * Returns the text after the last dot, in lower case. The dot must come after the last separator, / or \.
	 * The result is the same on all systems:
	 *   foo.txt   gives txt
	 *   a/b/c.JPG gives jpg
	 *   a/b.txt/c gives an empty string
	 *   a/b/c     gives an empty string
	 * The code comes from Apache Commons IO 1.1.
	 */
	public static String getFileExtension(final String fileName) {
		Assertion.check().isNotBlank(fileName);
		//---
		final String extension;
		final char extensionSeparator = '.';
		final char unixSeparator = '/';
		final char windowsSeparator = '\\';
		final int extensionPos = fileName.lastIndexOf(extensionSeparator);
		final int lastUnixPos = fileName.lastIndexOf(unixSeparator);
		final int lastWindowsPos = fileName.lastIndexOf(windowsSeparator);
		final int lastSeparator = Math.max(lastUnixPos, lastWindowsPos);
		final int index = lastSeparator > extensionPos ? -1 : extensionPos;
		if (index == -1) {
			extension = "";
		} else {
			extension = fileName.substring(index + 1).toLowerCase(Locale.ENGLISH);
		}
		return extension;
	}

	/**
	 * Replaces ${user.home}, ${user.dir} and ${java.io.tmpdir} with their values in the JVM.
	 * The values use / as the separator, also on Windows.
	 */
	public static String translatePath(final String path) {
		Assertion.check().isNotNull(path);
		//---
		String translatedPath = PATTERN_USER_HOME.matcher(path).replaceAll(USER_HOME_PATH);
		translatedPath = PATTERN_USER_DIR.matcher(translatedPath).replaceAll(USER_DIR_PATH);
		translatedPath = PATTERN_JAVA_IO_TMPDIR.matcher(translatedPath).replaceAll(JAVA_IO_TMPDIR_PATH);
		return translatedPath;
	}

	/**
	 * Refuses a path that contains .. or the char 0, to block a path traversal.
	 * Throws an IllegalStateException on a refused path.
	 */
	public static void checkUserPath(final String userPath) {
		Assertion.check()
				.isNotNull(userPath)
				.isTrue(!userPath.contains("..")
						&& userPath.indexOf((char) 0) == -1, //char 0
						USER_CHECK_ERROR_MSG);
	}

	/**
	 * Refuses a file name that contains /, \ or the char 0.
	 * Throws an IllegalStateException on a refused name.
	 */
	public static void checkUserFileName(final String userFileName) {
		Assertion.check()
				.isNotNull(userFileName)
				.isTrue(userFileName.indexOf('\\') == -1 //Windows path_separator
						&& userFileName.indexOf('/') == -1 //Linux path_separator
						&& userFileName.indexOf((char) 0) == -1, //char 0
						USER_CHECK_ERROR_MSG);
	}

	/**
	 * Replaces with _ the characters \ / : * ? " | { } and the two angle brackets.
	 */
	public static String sanitizeFileName(final String fileName) {
		Assertion.check().isNotBlank(fileName);
		//---
		return FILENAME_EXCLUSIONS_PATTERN.matcher(fileName).replaceAll("_");
	}

}
