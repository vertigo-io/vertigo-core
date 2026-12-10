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
package io.vertigo.core.plugins.param.xml;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.net.URL;
import java.util.Map;
import java.util.Optional;

import jakarta.inject.Inject;
import javax.xml.XMLConstants;
import javax.xml.parsers.ParserConfigurationException;
import javax.xml.parsers.SAXParser;
import javax.xml.parsers.SAXParserFactory;

import org.xml.sax.SAXException;

import io.vertigo.core.impl.param.ParamPlugin;
import io.vertigo.core.lang.Assertion;
import io.vertigo.core.lang.WrappedException;
import io.vertigo.core.param.Param;
import io.vertigo.core.param.ParamValue;
import io.vertigo.core.resource.ResourceManager;
import io.vertigo.core.util.FileUtil;
import io.vertigo.core.util.StringUtil;
import io.vertigo.core.util.XmlUtil;

/**
 * {@link ParamPlugin} that reads an XML config file.
 * - the plugin checks the file against the XSD vertigo-config_1_0.xsd
 * - the full name of a param is the name of its path, a dot, then its own name, as in server.host
 *
 * @author pchretien
 */
public final class XmlParamPlugin implements ParamPlugin {
	private final Map<String, Param> params;

	/**
	 * @param url the location of the file for the {@link ResourceManager}.
	 * It can contain ${user.home}, ${user.dir} or ${java.io.tmpdir}.
	 */
	@Inject
	public XmlParamPlugin(final ResourceManager resourceManager, @ParamValue("url") final String url) {
		Assertion.check()
				.isNotNull(resourceManager)
				.isNotBlank(url);
		//-----
		final URL configURL = resourceManager.resolve(FileUtil.translatePath(url));
		params = readXML(configURL);
	}

	@Override
	public Optional<Param> getParam(final String paramName) {
		Assertion.check().isNotBlank(paramName);
		//-----
		return Optional.ofNullable(params.get(paramName));
	}

	private static Map<String, Param> readXML(final URL configURL) {
		Assertion.check().isNotNull(configURL);
		//-----
		try {
			return doReadXML(configURL);
		} catch (final ParserConfigurationException pce) {
			throw WrappedException.wrap(pce, StringUtil.format("Parser configuration error (file {0}), when calling newSAXParser()", configURL.getPath()));
		} catch (final SAXException se) {
			throw WrappedException.wrap(se, StringUtil.format("Parsing error (file {0}), when calling parse()", configURL.getPath()));
		} catch (final IOException ioe) {
			throw WrappedException.wrap(ioe, StringUtil.format("I/O error (file {0}), when calling parse()", configURL.getPath()));
		}
	}

	private static Map<String, Param> doReadXML(final URL configURL) throws SAXException, IOException, ParserConfigurationException {
		xsdValidate(configURL);
		//---
		final XmlConfigHandler handler = new XmlConfigHandler();
		final SAXParserFactory factory = SAXParserFactory.newInstance();
		factory.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true);
		factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
		factory.setFeature("http://xml.org/sax/features/external-parameter-entities", false);

		final SAXParser saxParser = factory.newSAXParser();
		saxParser.parse(new BufferedInputStream(configURL.openStream()), handler);
		return handler.getParams();
	}

	private static void xsdValidate(final URL configURL) {
		//--- XSD validation
		final URL xsd = XmlParamPlugin.class.getResource("vertigo-config_1_0.xsd");
		XmlUtil.validateXmlByXsd(configURL, xsd);
		//--- end of the XSD validation
	}

}
