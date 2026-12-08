package org.dbpedia.moss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import org.apache.jena.riot.Lang;
import org.dbpedia.moss.app.MossUtils;
import org.dbpedia.moss.http.HttpConstants;
import org.junit.jupiter.api.Test;

import jakarta.servlet.http.HttpServletRequest;

/**
 * MossUtils.getAcceptLang picks the RDF serialization for entry and validation responses.
 */
public class AcceptLangTest {

    private static Lang acceptLang(String accept, Lang defaultLang) {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getHeader(HttpConstants.Headers.ACCEPT)).thenReturn(accept);
        return MossUtils.getAcceptLang(req, defaultLang);
    }

    @Test
    public void singleMediaType() {
        assertEquals(Lang.TURTLE, acceptLang("text/turtle", Lang.JSONLD));
        assertEquals(Lang.NTRIPLES, acceptLang("application/n-triples", Lang.JSONLD));
        assertEquals(Lang.TURTLE, acceptLang("text/turtle;q=0.9", Lang.JSONLD));
    }

    @Test
    public void missingOrWildcardAcceptGivesDefault() {
        assertEquals(Lang.JSONLD, acceptLang(null, Lang.JSONLD));
        assertEquals(Lang.JSONLD, acceptLang("", Lang.JSONLD));
        assertEquals(Lang.JSONLD, acceptLang("*/*", Lang.JSONLD));
        assertEquals(Lang.TURTLE, acceptLang("*/*", Lang.TURTLE));
    }

    @Test
    public void nonRdfTypesGiveDefault() {
        assertEquals(Lang.JSONLD, acceptLang("image/png", Lang.JSONLD));
        assertEquals(Lang.TURTLE, acceptLang("text/html, application/xhtml+xml", Lang.TURTLE));
    }

    @Test
    public void firstRdfTypeOfAListIsUsed() {
        assertEquals(Lang.TURTLE, acceptLang("text/turtle, application/n-triples;q=0.5", Lang.JSONLD));
        assertEquals(Lang.NTRIPLES, acceptLang("application/n-triples, text/turtle;q=0.5", Lang.JSONLD));
        assertEquals(Lang.JSONLD, acceptLang("application/ld+json, text/turtle", Lang.TURTLE));
        assertEquals(Lang.TURTLE, acceptLang("image/png, text/turtle", Lang.JSONLD));
    }

    @Test
    public void higherQualityWins() {
        assertEquals(Lang.TURTLE, acceptLang("application/n-triples;q=0.5, text/turtle", Lang.JSONLD));
        assertEquals(Lang.NTRIPLES, acceptLang("text/turtle;q=0, application/n-triples", Lang.JSONLD));
        assertEquals(Lang.JSONLD, acceptLang("text/turtle;q=0, text/html", Lang.JSONLD));
    }

    @Test
    public void wildcardBeforeAnRdfTypeGivesDefault() {
        assertEquals(Lang.JSONLD, acceptLang("*/*, text/turtle", Lang.JSONLD));
        assertEquals(Lang.TURTLE, acceptLang("*/*;q=0.1, text/turtle", Lang.JSONLD));
    }
}
