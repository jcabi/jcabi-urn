/*
 * SPDX-FileCopyrightText: Copyright (c) 2012-2026 Yegor Bugayenko
 * SPDX-License-Identifier: MIT
 */
package com.jcabi.urn;

import com.jcabi.urn.mock.URNMocker;
import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import org.apache.commons.lang3.SerializationUtils;
import org.hamcrest.CustomTypeSafeMatcher;
import org.hamcrest.MatcherAssert;
import org.hamcrest.Matchers;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/**
 * Uniform Resource Name (URN), tests.
 *
 * @since 0.6
 * @checkstyle AbbreviationAsWordInNameCheck (500 lines)
 */
final class URNTest {

    /**
     * A terminal wildcard belongs to the URN pattern, outside its query.
     */
    @Test
    void excludesTerminalWildcardFromParameterValues() {
        MatcherAssert.assertThat(
            "only the encoded asterisk belongs to the parameter value",
            URN.create("urn:test:payload?name=abc%2A*").param("name"),
            Matchers.equalTo("abc*")
        );
    }

    /**
     * A parameter without a value retains its name before a wildcard.
     */
    @Test
    void excludesTerminalWildcardFromParameterNames() {
        MatcherAssert.assertThat(
            "the flag should exist with an empty value",
            URN.create("urn:test:payload?other=one&flag*").param("flag"),
            Matchers.equalTo("")
        );
    }

    /**
     * The first parameter is inserted before a terminal wildcard.
     */
    @Test
    void addsFirstParameterBeforeWildcard() {
        MatcherAssert.assertThat(
            "should keep the wildcard after the first parameter",
            URN.create("urn:test:payload*").param("a", "b").toString(),
            Matchers.equalTo("urn:test:payload?a=b*")
        );
    }

    /**
     * Updating a parameter must retain the wildcard and unrelated parameters.
     */
    @Test
    void overwritesParameterAndPreservesWildcard() {
        MatcherAssert.assertThat(
            "should keep the wildcard after reordered parameters",
            URN.create("urn:test:payload?other=one&a=b*").param("a", "c").toString(),
            Matchers.equalTo("urn:test:payload?a=c&other=one*")
        );
    }

    /**
     * A literal wildcard and encoded asterisks remain distinct.
     */
    @Test
    void preservesEncodedAsterisksAndWildcard() {
        MatcherAssert.assertThat(
            "should keep both encoded asterisks and the terminal wildcard",
            URN.create("urn:test:payload%2A?flag&other=abc%2A*")
                .param("a", "*").toString(),
            Matchers.equalTo("urn:test:payload%2A?a=%2A&flag&other=abc%2A*")
        );
    }

    /**
     * Without a literal terminal wildcard, none is added.
     */
    @Test
    void doesNotTurnEncodedAsteriskIntoWildcard() {
        MatcherAssert.assertThat(
            "should keep an encoded asterisk without introducing a wildcard",
            URN.create("urn:test:payload%2A").param("a", "*").toString(),
            Matchers.equalTo("urn:test:payload%2A?a=%2A")
        );
    }

    /**
     * An empty namespace-specific string can also end in a wildcard.
     */
    @Test
    void addsParameterToEmptyNssBeforeWildcard() {
        MatcherAssert.assertThat(
            "should keep an empty NSS and a terminal wildcard",
            URN.create("urn:test:*").param("flag", "").toString(),
            Matchers.equalTo("urn:test:?flag*")
        );
    }

    /**
     * URN can be instantiated from plain text and provides correct NID.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void instantiatesFromTextWithCorrectNid() throws Exception {
        MatcherAssert.assertThat(
            "should provide correct NID",
            new URN("urn:jcabi:jeff%20lebowski%2540").nid(),
            Matchers.equalTo("jcabi")
        );
    }

    /**
     * URN can be instantiated from plain text and provides correct NSS.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void instantiatesFromTextWithCorrectNss() throws Exception {
        MatcherAssert.assertThat(
            "should provide correct NSS",
            new URN("urn:jcabi:jeff%20lebowski%2540").nss(),
            Matchers.equalTo("jeff lebowski%40")
        );
    }

    /**
     * Query parameters and wildcards are not part of the NSS.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void excludesParamsAndWildcardFromNss() throws Exception {
        for (final String text : Arrays.asList(
            "urn:foo:bar?a=b", "urn:foo:bar*", "urn:foo:bar?a=b*",
            "urn:foo:bar?a=b&c=d", "urn:foo:bar?flag"
        )) {
            MatcherAssert.assertThat(
                "should exclude query parameters and the trailing wildcard",
                new URN(text).nss(),
                Matchers.equalTo("bar")
            );
        }
    }

    /**
     * Encoded delimiters belong to the NSS and are decoded only once.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void preservesEncodedDelimitersInNss() throws Exception {
        for (final String suffix : Arrays.asList("", "*", "?a=b", "?a=b*")) {
            MatcherAssert.assertThat(
                "should strip delimiters before decoding the NSS",
                new URN("urn:foo:bar%3Fa%3Db%253F%2A".concat(suffix)).nss(),
                Matchers.equalTo("bar?a=b%3F*")
            );
        }
    }

    /**
     * Empty NSS values remain empty with parameters and wildcards.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void preservesEmptyNssWithParamsAndWildcard() throws Exception {
        for (final String text : Arrays.asList(
            "urn:foo:", "urn:foo:?a=b", "urn:foo:*", "urn:foo:?a=b*",
            "urn:void:", "urn:void:?a=b", "urn:void:*", "urn:void:?a=b*"
        )) {
            MatcherAssert.assertThat(
                "should accept an empty NSS with parameters and a wildcard",
                new URN(text).nss(),
                Matchers.equalTo("")
            );
        }
    }

    /**
     * URN can encode NSS properly.
     */
    @Test
    void encodesNssAsRequiredByUrlSyntax() {
        MatcherAssert.assertThat(
            "should encode NSS correctly",
            new URN("test", "walter sobchak!").toString(),
            Matchers.equalTo("urn:test:walter%20sobchak%21")
        );
    }

    /**
     * Escaped low bytes retain their value and any following hex character.
     */
    @Test
    void roundTripsLowBytesInNss() {
        final String low = Character.toString((char) 0x0A);
        for (final String text : Arrays.asList(
            low, low.concat("A"), Character.toString((char) 0x01).concat("f")
        )) {
            MatcherAssert.assertThat(
                "should preserve escaped bytes and following characters",
                new URN("test", text).nss(),
                Matchers.equalTo(text)
            );
        }
    }

    /**
     * An escaped low byte produces a valid URI.
     */
    @Test
    void convertsLowByteInNssToUri() {
        MatcherAssert.assertThat(
            "should produce a complete percent escape",
            new URN("test", Character.toString((char) 0x0A)).toURI().toString(),
            Matchers.equalTo("urn:test:%0A")
        );
    }

    /**
     * URN can throw exception when text is NULL.
     */
    @Test
    void throwsExceptionWhenTextIsNull() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new URN(null)
        );
    }

    /**
     * URN can be instantiated from components with correct NID.
     */
    @Test
    void instantiatesFromComponentsWithCorrectNid() {
        MatcherAssert.assertThat(
            "should preserve NID",
            new URN("foo", "萖 test").nid(),
            Matchers.equalTo("foo")
        );
    }

    /**
     * URN can be instantiated from components with correct NSS.
     */
    @Test
    void instantiatesFromComponentsWithCorrectNss() {
        MatcherAssert.assertThat(
            "should preserve NSS",
            new URN("bar", "萖 & 萕 *&^%$#@!-~`\"'").nss(),
            Matchers.equalTo("萖 & 萕 *&^%$#@!-~`\"'")
        );
    }

    /**
     * URN can be converted to URI.
     */
    @Test
    void convertsToUri() {
        MatcherAssert.assertThat(
            "should convert to URI",
            new URN("baz", "test").toURI(),
            Matchers.instanceOf(URI.class)
        );
    }

    /**
     * URN can throw exception when NID is NULL.
     */
    @Test
    void throwsExceptionWhenNidIsNull() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new URN(null, "some-test-nss")
        );
    }

    /**
     * URN can throw exception when NSS is NULL.
     */
    @Test
    void throwsExceptionWhenNssIsNull() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new URN("namespace1", null)
        );
    }

    /**
     * URN can be tested for equivalence of another URN.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void comparesForEquivalence() throws Exception {
        MatcherAssert.assertThat(
            "should be equal",
            new URN("urn:foo:some-other-specific-string"),
            Matchers.equalTo(new URN("urn:foo:some-other-specific-string"))
        );
    }

    /**
     * URN can be tested for equivalence with another URI.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void comparesForEquivalenceWithUri() throws Exception {
        MatcherAssert.assertThat(
            "should not be equal to URI",
            new URN("urn:foo:somespecificstring"),
            Matchers.not(
                Matchers.<Object>equalTo(new URI("urn:foo:somespecificstring"))
            )
        );
    }

    /**
     * URN can be tested for equivalence with string.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void comparesForEquivalenceWithString() throws Exception {
        MatcherAssert.assertThat(
            "should not be equal to String",
            new URN("urn:foo:sometextastext"),
            Matchers.not(Matchers.<Object>equalTo("urn:foo:sometextastext"))
        );
    }

    /**
     * URN can be converted to string.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void convertsToString() throws Exception {
        MatcherAssert.assertThat(
            "should convert to string",
            new URN("urn:foo:textofurn").toString(),
            Matchers.equalTo("urn:foo:textofurn")
        );
    }

    /**
     * URN can catch incorrect syntax.
     */
    @Test
    void catchesIncorrectURNSyntax() {
        Assertions.assertThrows(
            URISyntaxException.class,
            () -> new URN("some incorrect name")
        );
    }

    /**
     * Validation rejects a reserved namespace without throwing.
     */
    @Test
    void rejectsReservedNamespaceInValidation() {
        MatcherAssert.assertThat(
            "should report a reserved namespace as invalid",
            URN.isValid("urn:urn:hello"),
            Matchers.equalTo(false)
        );
    }

    /**
     * URN can pass correct syntax and round-trip.
     */
    @Test
    void passesCorrectURNSyntaxAndRoundTrips() {
        MatcherAssert.assertThat(
            "should round-trip all valid URNs",
            Arrays.asList(
                "URN:hello:test",
                "urn:foo:some%20text%20with%20spaces",
                "urn:a:",
                "urn:a:?alpha=50",
                "urn:a:?boom",
                "urn:a:test?123",
                "urn:a:test?1a2b3c",
                "urn:a:test?1A2B3C",
                "urn:a:?alpha=abccde%20%45%4Fme",
                "urn:woquo:ns:pa/procure/BalanceRecord?name=*",
                "urn:a:?alpha=50&beta=u%20worksfine",
                "urn:verylongnamespaceid:",
                "urn:a:?alpha=50*",
                "urn:a:b/c/d"
            ),
            Matchers.everyItem(
                Matchers.is(
                    new CustomTypeSafeMatcher<String>("a round-trippable URN") {
                        @Override
                        protected boolean matchesSafely(final String text) {
                            return URN.isValid(text)
                                && URN.create(URN.create(text).toString())
                                    .equals(URN.create(text));
                        }
                    }
                )
            )
        );
    }

    /**
     * URN can throw exception for incorrect syntax.
     */
    @Test
    void throwsExceptionForIncorrectURNSyntax() {
        final String[] texts = {
            "abc",
            "",
            "urn::",
            "urn:urn:hello",
            "urn:incorrect namespace name with spaces:test",
            "urn:abc+foo:test-me",
            "urn:test:?abc?",
            "urn:test:?abc=incorrect*value",
            "urn:test:?abc=invalid-symbols:^%$#&@*()!-in-argument-value",
            "urn:incorrect%20namespace:",
            "urn:verylongnameofanamespaceverylongnameofanamespace:",
            "urn:test:spaces are not allowed here",
            "urn:test:unicode-has-to-be-encoded:蔔",
        };
        for (final String text : texts) {
            Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> URN.create(text),
                String.format("%s cannot be a valid URN", text)
            );
        }
    }

    /**
     * URN can be "empty".
     */
    @Test
    void emptyURNIsAFirstClassCitizen() {
        MatcherAssert.assertThat(
            "should be empty",
            new URN().isEmpty(),
            Matchers.equalTo(true)
        );
    }

    /**
     * URN can be "empty" only in one form.
     */
    @Test
    void emptyURNHasOnlyOneVariant() {
        Assertions.assertThrows(
            IllegalArgumentException.class,
            () -> new URN("void", "it-is-impossible-to-have-any-NSS-here")
        );
    }

    /**
     * URN can be "empty" only in one form, with from-text ctor.
     */
    @Test
    void emptyURNHasOnlyOneVariantWithTextCtor() {
        Assertions.assertThrows(
            URISyntaxException.class,
            () -> new URN("urn:void:it-is-impossible-to-have-any-NSS-here")
        );
    }

    /**
     * URN can match a pattern.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void matchesPatternWithAnotherURN() throws Exception {
        MatcherAssert.assertThat(
            "matches",
            new URN("urn:test:file").matches("urn:test:*")
        );
    }

    /**
     * URN can encode params in string representation.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void encodesParamsInStringRepresentation() throws Exception {
        MatcherAssert.assertThat(
            "should encode param correctly",
            new URN("urn:test:x?bb")
                .param("bar", "蔔 value?")
                .toString(),
            Matchers.containsString("bar=%E8%94%94%20value%3F")
        );
    }

    /**
     * Parameter names cannot introduce additional query fields.
     */
    @Test
    void rejectsInvalidParameterNames() {
        for (final String name : Arrays.asList(
            "alpha&beta", "alpha=x&beta", "", "alpha?beta", "alpha-beta"
        )) {
            Assertions.assertThrows(
                IllegalArgumentException.class,
                () -> new URN("urn:test:payload").param(name, "value"),
                "should reject names outside the query grammar"
            );
        }
    }

    /**
     * Supported parameter names preserve their values.
     */
    @Test
    void roundTripsSupportedParameterNames() {
        for (final String name : Arrays.asList("alpha", "a_1", "123", "ABC")) {
            MatcherAssert.assertThat(
                "should preserve a supported parameter name",
                URN.create("urn:test:payload").param(name, "value").param(name),
                Matchers.equalTo("value")
            );
        }
    }

    /**
     * URN can retrieve empty param value.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void retrievesEmptyParamValue() throws Exception {
        MatcherAssert.assertThat(
            "should retrieve empty param",
            new URN("urn:test:x?bb").param("bb"),
            Matchers.equalTo("")
        );
    }

    /**
     * URN can retrieve unicode param value.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void retrievesUnicodeParamValue() throws Exception {
        MatcherAssert.assertThat(
            "should retrieve unicode param",
            new URN("urn:test:x?bb")
                .param("crap", "@!$#^гiu**76ॅ")
                .param("crap"),
            Matchers.equalTo("@!$#^гiu**76ॅ")
        );
    }

    /**
     * URN can fetch a pure part (without params) from itself.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void fetchesBodyWithoutParams() throws Exception {
        MatcherAssert.assertThat(
            new URN("urn:test:something?a=9&b=4").pure(),
            Matchers.equalTo(new URN("urn:test:something"))
        );
    }

    /**
     * URN can be serialized.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void serializesToBytes() throws Exception {
        MatcherAssert.assertThat(
            "should deserialize to same value",
            ((URN) SerializationUtils.deserialize(
                SerializationUtils.serialize(
                    new URN("urn:test:some-data-to-serialize")
                )
            )).toString(),
            Matchers.equalTo("urn:test:some-data-to-serialize")
        );
    }

    /**
     * URN can be persistent in params ordering.
     *
     * @throws Exception If there is some problem inside
     */
    @Test
    void persistsOrderingOfParams() throws Exception {
        final List<String> params = Arrays.asList(
            "ft", "sec", "9", "123", "a1b2c3", "A", "B", "C"
        );
        URN first = new URN("urn:test:x");
        URN second = first;
        for (final String param : params) {
            first = first.param(param, "");
        }
        Collections.shuffle(params);
        for (final String param : params) {
            second = second.param(param, "");
        }
        MatcherAssert.assertThat(first, Matchers.equalTo(second));
    }

    /**
     * URN can be mocked.
     */
    @Test
    void mocksUrnWithAMocker() {
        MatcherAssert.assertThat(
            new URNMocker().mock(),
            Matchers.not(Matchers.equalTo(new URNMocker().mock()))
        );
    }

    /**
     * URN can be lexical equivalent according to RFC 2144, section 6.
     *
     * @see <a href="http://www.ietf.org/rfc/rfc2141.txt"/>
     * @see <a href="https://github.com/jcabi/jcabi-urn/issues/8">issue</a>
     */
    @Test
    @Disabled
    void checkLexicalEquivalence() {
        final String[] urns = {
            "URN:foo:a123,456",
            "urn:foo:a123,456",
            "urn:FOO:a123,456",
            "urn:foo:a123%2C456",
            "URN:FOO:a123%2c456",
        };
        for (final String first : urns) {
            for (final String second : urns) {
                MatcherAssert.assertThat(
                    URN.create(first),
                    Matchers.equalTo(URN.create(second))
                );
            }
        }
    }
}
