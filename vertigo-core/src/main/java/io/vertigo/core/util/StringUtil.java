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

import java.text.MessageFormat;
import java.util.regex.Pattern;

import io.vertigo.core.lang.Assertion;

/**
 * Tests and transforms strings: blank test, case conversion, replacement and message format.
 *
 * @author pchretien
 */
public final class StringUtil {
	private static final Pattern UPPER_CAMEL_CASE_PATTERN = Pattern.compile("[A-Z][a-zA-Z0-9]*");
	private static final Pattern LOWER_CAMEL_CASE_PATTERN = Pattern.compile("[a-z][a-zA-Z0-9]*");

	private StringUtil() {
		//private constructor
	}

	/**
	 * Returns true for null, for an empty string, and for a string with only white space ({@link Character#isWhitespace(int)}).
	 */
	public static boolean isBlank(final String strValue) {
		return strValue == null || strValue.isBlank();
	}

	public static String first2LowerCase(final String strValue) {
		Assertion.check().isNotNull(strValue);
		//-----
		if (strValue.isEmpty() || !Character.isUpperCase(strValue.codePointAt(0))) {
			return strValue;
		}
		return Character.toLowerCase(strValue.charAt(0)) + strValue.substring(1);
	}

	public static String first2UpperCase(final String strValue) {
		Assertion.check().isNotNull(strValue);
		//-----
		if (strValue.isEmpty() || !Character.isLowerCase(strValue.codePointAt(0))) {
			return strValue;
		}
		return Character.toUpperCase(strValue.charAt(0)) + strValue.substring(1);
	}

	/**
	 * Converts XXX_YYY_ZZZ to xxxYyyZzz.
	 * - the string must not be empty, and must not contain __
	 * - a letter followed by a digit needs a _ between them: XXX_1, not XXX1
	 */
	public static String constToLowerCamelCase(final String str) {
		return constToCamelCase(str, false);
	}

	/**
	 * Converts XXX_YYY_ZZZ to XxxYyyZzz, with the rules of {@link #constToLowerCamelCase}.
	 */
	public static String constToUpperCamelCase(final String str) {
		return constToCamelCase(str, true);
	}

	private static String constToCamelCase(final String str, final boolean first2UpperCase) {
		Assertion.check()
				.isNotNull(str)
				.isTrue(str.length() > 0, "Invalid string to transform (must not be empty)")
				.isFalse(str.contains("__"), "Invalid string to transform : {0} (__ is forbidden)", str);
		//-----
		final StringBuilder result = new StringBuilder();
		boolean upper = first2UpperCase;
		Boolean digit = null;
		final int length = str.length();
		char c;
		for (int i = 0; i < length; i++) {
			c = str.charAt(i);
			if (c == '_') {
				if (digit != null
						&& digit
						&& i + 1 < length && Character.isDigit(str.charAt(i + 1))) {
					result.append('_');
				}
				digit = null;
				upper = true;
			} else {
				if (digit != null) {
					Assertion.check().isTrue(digit || !Character.isDigit(c), "Invalid string to transform : {0} (letters followed by digits must always be separated by _)", str);
				}
				digit = Character.isDigit(c);

				if (upper) {
					result.append(Character.toUpperCase(c));
					upper = false;
				} else {
					result.append(Character.toLowerCase(c));
				}
			}
		}
		return result.toString();
	}

	/**
	 * Converts XxxYyyZzz or xxxYyyZzz to XXX_YYY_ZZZ. A group of digits starts a new word, as an upper-case letter does.
	 * Examples:
	 *   XxxYZzz gives XXX_Y_ZZZ
	 *   Xxx123 gives XXX_123
	 *   Xxx123Y gives XXX_123_Y
	 *   Xxx123y gives XXX_123Y
	 */
	public static String camelToConstCase(final String str) {
		return camelToConstCase(str, false);
	}

	/**
	 * Converts XxxYyyZzz or xxxYyyZzz to xxx_yyy_zzz, with the rules of {@link #camelToConstCase(String)}.
	 */
	public static String camelToSnakeCase(final String str) {
		return camelToConstCase(str, true);
	}

	private static String camelToConstCase(final String str, final boolean lowerCase) {
		Assertion.check()
				.isNotNull(str)
				.isTrue(str.length() > 0, "Invalid string to transform");
		//-----
		final StringBuilder result = new StringBuilder();
		final int length = str.length();
		char c;
		boolean isDigit = false;
		for (int i = 0; i < length; i++) {
			c = str.charAt(i);
			if (Character.isDigit(c) || c == '_') {
				if (i > 0 && !isDigit) {
					result.append('_');
				}
				isDigit = true;
			} else if (Character.isUpperCase(c)) {
				if (i > 0) {
					result.append('_');
				}
				isDigit = false;
			} else {
				isDigit = false;
			}
			result.append(lowerCase ? Character.toLowerCase(c) : Character.toUpperCase(c));
		}
		return result.toString();
	}

	/**
	 * Returns true when the string starts with an upper-case letter, and has only ASCII letters and digits.
	 */
	public static boolean isUpperCamelCase(final String testString) {
		return UPPER_CAMEL_CASE_PATTERN.matcher(testString).matches();
	}

	/**
	 * Returns true when the string starts with a lower-case letter, and has only ASCII letters and digits.
	 */
	public static boolean isLowerCamelCase(final String testString) {
		return LOWER_CAMEL_CASE_PATTERN.matcher(testString).matches();
	}

	/**
	 * Returns true only for a-z, A-Z and 0-9: a letter with an accent gives false.
	 */
	public static boolean isSimpleLetterOrDigit(final char c) {
		return c >= 'a' && c <= 'z' || c >= 'A' && c <= 'Z' || c >= '0' && c <= '9';
	}

	/**
	 * Replaces each occurrence of oldStr, from left to right. The method does not search the new text again.
	 *
	 * @param oldStr must not be empty
	 */
	public static String replace(final String str, final String oldStr, final String newStr) {
		Assertion.check()
				.isNotNull(str)
				.isNotNull(oldStr)
				.isTrue(oldStr.length() > 0, "The string to replace must not be empty")
				.isNotNull(newStr);
		//-----
		return str.replace(oldStr, newStr);
	}

	/**
	 * Replaces each occurrence of oldStr in the StringBuilder itself, from left to right. The method does not search the new text again.
	 *
	 * @param oldStr must not be empty
	 */
	public static void replace(final StringBuilder str, final String oldStr, final String newStr) {
		Assertion.check()
				.isNotNull(str)
				.isNotNull(oldStr)
				.isTrue(oldStr.length() > 0, "The string to replace must not be empty")
				.isNotNull(newStr);
		//-----
		int index = str.indexOf(oldStr);
		while (index != -1) {
			str.replace(index, index + oldStr.length(), newStr);
			index = str.indexOf(oldStr, index + newStr.length());
		}
	}

	/**
	 * Formats the message with {@link MessageFormat}: {0} takes the first argument, {1} the second.
	 * - with no argument, the method returns the message as it is
	 * - ' and '' both give one quote: a quote is not an escape character, as it is in MessageFormat
	 * - a brace that is not part of an argument is written \{ or \}
	 * - {{ and }} stay as they are
	 * - a number argument uses the number format of the locale of the JVM: 1234 can give 1,234
	 */
	public static String format(final String msg, final Object... params) {
		Assertion.check().isNotNull(msg);
		//-----
		if (params == null || params.length == 0) {
			return msg;
		}

		//Text tokens replace the escaped braces, and come back after MessageFormat.
		//The quotes of MessageFormat ('{' and '}') fail when two braces are side by side:
		//for example \{\} gives '{''}', and MessageFormat reads the two quotes in the middle as one quote character.
		//The result is then wrong.
		//Text tokens with no quote do not have this problem.
		final String PL_LB = "<VBRACEOPEN/>";
		final String PL_RB = "<VBRACECLOSE/>";
		final StringBuilder newMsg = new StringBuilder(msg);

		//a quote is a plain character: '' and ' both give one quote
		replace(newMsg, "''", "'");
		replace(newMsg, "'", "''");

		replace(newMsg, "{{", PL_LB + PL_LB);
		replace(newMsg, "}}", PL_RB + PL_RB);
		replace(newMsg, "\\{", PL_LB);
		replace(newMsg, "\\}", PL_RB);

		final String result = MessageFormat.format(newMsg.toString(), params);

		newMsg.setLength(0);
		newMsg.append(result);

		replace(newMsg, PL_LB, "{");
		replace(newMsg, PL_RB, "}");

		return newMsg.toString();
	}

}
