package org.dbpedia.moss;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

import org.dbpedia.moss.app.ENV;
import org.dbpedia.moss.app.MossConfiguration;
import org.dbpedia.moss.facets.FacetsResource;
import org.dbpedia.moss.http.HttpConstants;
import org.dbpedia.moss.modules.ModulesResource;
import org.dbpedia.moss.terminologies.TerminologiesResource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.ws.rs.core.Response;

/**
 * A request without an Accept header, or with "Accept: *&#47;*", accepts any media type,
 * so the read endpoints must answer with their default representation instead of 406.
 */
public class ContentNegotiationTest {

    /** No Accept header (null), an empty one, and an explicit wildcard. */
    private static final List<String> ANY_ACCEPT = Arrays.asList(null, "", "*/*");

    @BeforeEach
    public void setup() throws Exception {
        ENV.setTestVariable("CONFIG_PATH", "./config");
        ENV.setTestVariable("MOSS_BASE_URL", "http://localhost:8080");
        ENV.setTestVariable("GSTORE_BASE_URL", "http://localhost:5003");
        ENV.setTestVariable("USER_DATABASE_PATH", "./devenv/users.db");
        MossConfiguration.initialize(new File(ENV.CONFIG_PATH));
    }

    private static HttpServletRequest request(String accept) {
        HttpServletRequest req = mock(HttpServletRequest.class);
        when(req.getHeader(HttpConstants.Headers.ACCEPT)).thenReturn(accept);
        return req;
    }

    private static <T> void assertJsonForAnyAccept(T resource, Function<T, Response> call) {
        for (String accept : ANY_ACCEPT) {
            HandlerTestSupport.bindRequest(resource, request(accept));
            Response response = call.apply(resource);
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus(), "Accept: " + accept);
            String contentType = String.valueOf(response.getMediaType());
            assertTrue(contentType.contains("json"), "Accept: " + accept + " gave " + contentType);
        }
    }

    @Test
    public void listModulesAcceptsAnyMediaType() {
        assertJsonForAnyAccept(new ModulesResource(), ModulesResource::listModules);
    }

    @Test
    public void getModuleAcceptsAnyMediaType() {
        assertJsonForAnyAccept(new ModulesResource(), r -> r.getModule("keyword"));
    }

    @Test
    public void listFacetsAcceptsAnyMediaType() {
        assertJsonForAnyAccept(new FacetsResource(), FacetsResource::listFacets);
    }

    @Test
    public void getFacetAcceptsAnyMediaType() {
        assertJsonForAnyAccept(new FacetsResource(), r -> r.getFacet("keyword"));
    }

    @Test
    public void listTerminologiesAcceptsAnyMediaType() {
        assertJsonForAnyAccept(new TerminologiesResource(), TerminologiesResource::listTerminologies);
    }

    @Test
    public void getTerminologyAcceptsAnyMediaType() {
        assertJsonForAnyAccept(new TerminologiesResource(), r -> r.getTerminology("oeo"));
    }

    @Test
    public void terminologyDataAcceptsAnyMediaType() {
        TerminologiesResource resource = new TerminologiesResource();
        for (String accept : ANY_ACCEPT) {
            HandlerTestSupport.bindRequest(resource, request(accept));
            Response response = resource.getTerminologyData("oeo");
            assertEquals(Response.Status.OK.getStatusCode(), response.getStatus(), "Accept: " + accept);
            assertEquals(HttpConstants.MediaTypes.TEXT_TURTLE, String.valueOf(response.getMediaType()),
                    "Accept: " + accept);
        }
    }

    @Test
    public void unsupportedMediaTypeIsStillNotAcceptable() {
        ModulesResource resource = new ModulesResource();
        HandlerTestSupport.bindRequest(resource, request("image/png"));
        assertEquals(Response.Status.NOT_ACCEPTABLE.getStatusCode(), resource.listModules().getStatus());
    }
}
