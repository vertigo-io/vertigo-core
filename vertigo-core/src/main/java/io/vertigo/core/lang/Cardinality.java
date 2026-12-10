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
package io.vertigo.core.lang;

/**
 * How many values a field or a link accepts, with the symbol of each case.
 *
 * @author pchretien
 */
public enum Cardinality {
	/** Zero or one value: the value can be null. Symbol: ? */
	OPTIONAL_OR_NULLABLE,
	/** Exactly one value. Symbol: 1 */
	ONE,
	/** Zero or more values, in a collection. Symbol: * */
	MANY;

	public boolean isOptionalOrNullable() {
		return OPTIONAL_OR_NULLABLE == this;
	}

	public boolean hasOne() {
		return ONE == this;
	}

	public boolean hasMany() {
		return MANY == this;
	}

	/**
	 * Accepts the symbols ?, 1 and *. Throws a VSystemException for any other symbol.
	 */
	public static Cardinality fromSymbol(final String sCardinality) {
		Assertion.check().isNotBlank(sCardinality);
		//---
		return switch (sCardinality) {
			case "?" -> OPTIONAL_OR_NULLABLE;
			case "1" -> ONE;
			case "*" -> MANY;
			default -> throw new VSystemException("Unknown cardinality symbol : '{0}'. Supported cardinalities are '?' for optional, '1' for one and '*' for many ", sCardinality);
		};
	}

	/**
	 * Returns the symbol that {@link #fromSymbol} reads: ?, 1 or *.
	 */
	public String toSymbol() {
		return switch (this) {
			case OPTIONAL_OR_NULLABLE -> "?";
			case ONE -> "1";
			case MANY -> "*";
		};
	}

}
