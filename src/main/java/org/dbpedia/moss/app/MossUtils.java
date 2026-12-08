package org.dbpedia.moss.app;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.MalformedURLException;
import java.net.URI;
import java.net.URISyntaxException;
import java.net.URL;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.apache.http.client.utils.URIBuilder;
import org.apache.jena.atlas.web.ContentType;
import org.apache.jena.rdf.model.Model;
import org.apache.jena.rdf.model.Resource;
import org.apache.jena.rdf.model.Statement;
import org.apache.jena.riot.Lang;
import org.apache.jena.riot.RDFLanguages;
import org.dbpedia.moss.users.UserDatabaseManager;
import org.dbpedia.moss.users.UserInfo;
import org.dbpedia.moss.entries.ValidationException;

import jakarta.servlet.http.HttpServletRequest;

public final class MossUtils {

    public static final Pattern BASE_REGEX = Pattern.compile("^(https?://[^/]+)");

    public static String getValFromArray(String[] str_array) {
        if (str_array == null) {
            return "";
        } else {
            return str_array[0];
        }
    }

    public static String createAnnotationFileURI(String baseURL, String modType, String databusIdentifier) {
        List<String> pathSegments = new ArrayList<>();

        databusIdentifier = databusIdentifier.replaceAll("http[s]?://", "");
        String[] resourceSegments = databusIdentifier.split("/");

        pathSegments.add("g");

        pathSegments.addAll(Arrays.asList(resourceSegments));

        String fileName = modType.toLowerCase() + ".jsonld";
        pathSegments.add(fileName);

        return buildURL(baseURL, pathSegments);
    }

    public static String buildURL(String baseURL, List<String> pathSegments) {
        String identifier = "";
        try {
            URIBuilder builder = new URIBuilder(baseURL);
            builder.setPathSegments(pathSegments);

            identifier = builder.build().toString();
        } catch (URISyntaxException e) {
        }
        return identifier;
    }

    public static String extractBaseFromURL(String uri) {
        Matcher m = BASE_REGEX.matcher(uri);

        String result;

        if (m.find()) {
            result = m.group(1);
        } else {
            result = null;
        }
        return result;
    }

    public static boolean dateIsInRange(LocalDate date, LocalDate startDate, LocalDate endDate) {

        if (startDate != null && endDate != null) {
            // if both set ->
        } else if (startDate == null && endDate != null) {

        } else if (startDate != null) {

        } else {
            // if both not set -> everything is in range
            return true;
        }
        return false;
    }

    public static String fetchJSON(String urlString) throws IOException, URISyntaxException {
        StringBuilder result = new StringBuilder();
        URL url = new URI(urlString).toURL();
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setRequestMethod("GET");

        try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
            String line;
            while ((line = reader.readLine()) != null) {
                result.append(line);
            }
        } finally {
            connection.disconnect();
        }

        return result.toString();
    }

    public static String getMossDocumentUri(String mossBaseUrl, String databusDistributionUriFragments,
            String layerName, String fileExtension) {
        return mossBaseUrl + "/g/" + databusDistributionUriFragments + layerName.toLowerCase() + fileExtension;
    }

    public static String readToString(InputStream inputStream) throws IOException {
        StringBuilder stringBuilder;
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream))) {
            stringBuilder = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                stringBuilder.append(line).append("\n");
            }
        }

        String result = stringBuilder.toString().replaceAll("^\s+|\s+$", "");
        return result;
    }

    public static String getRequestBaseURL(HttpServletRequest req) {
        // Get the protocol (http or https)
        String protocol = req.getScheme();

        // Get the server name
        String serverName = req.getServerName();

        // Get the server port
        int serverPort = req.getServerPort();

        // Construct the base URL
        String baseURL = protocol + "://" + serverName;
        if ((protocol.equals("http") && serverPort != 80) || (protocol.equals("https") && serverPort != 443)) {
            baseURL += ":" + serverPort;
        }

        return baseURL;
    }

    public static String pruneSlashes(String value) {
        if (value == null) {
            return null;
        }

        while (value.endsWith("/")) {
            value = value.substring(0, value.length() - 1);
        }

        while (value.startsWith("/")) {
            value = value.substring(1);
        }

        return value;
    }

    public static boolean isValidResourceURI(String resourceUri) {
        try {
            new URI(resourceUri).toURL();
            return true;
        } catch (MalformedURLException | URISyntaxException e) {
            return false;
        }
    }

    public static String getGStoreRepo(String resourceUri) throws MalformedURLException, URISyntaxException {
        URL resourceURL = new URI(resourceUri).toURL();
        return resourceURL.getHost();
    }

    public static String noTrailingSlash(String path) {

        while (path.endsWith("/")) {
            path = path.substring(0, path.length() - 1);
        }

        return path;
    }

    public static String getGStorePath(String resourceURI, String layerName)
            throws MalformedURLException, URISyntaxException {
        resourceURI = resourceURI.replace("#", "%23");
        URL resourceURL = new URI(resourceURI).toURL();
        String path = resourceURL.getPath();
        return path + "/" + layerName;
    }

    public static String createDocumentURI(String base, String repo, String path) {

        if (repo.startsWith("/")) {
            repo = repo.substring(1);
        }

        if (repo.endsWith("/")) {
            repo = repo.substring(0, repo.length() - 1);
        }

        if (path.startsWith("/")) {
            path = path.substring(1);
        }

        return base + "/g/" + repo + "/" + path;
    }

    public static String getEntryUri(String baseUrl, String resource, String layerName)
            throws MalformedURLException, URISyntaxException {
        resource = resource.replace("#", "/");
        String databusResourceURIFragments = MossUtils.getMossDocumentUriFragments(resource);
        return baseUrl + "/entries/" + databusResourceURIFragments + "/" + layerName;
    }

    public static String getMossDocumentUriFragments(String resourceURI) throws MalformedURLException, URISyntaxException {
        resourceURI = resourceURI.replace("#", "%23");

        URL resourceURL;
        resourceURL = new URI(resourceURI).toURL();
        String host = resourceURL.getHost();
        String path = resourceURL.getPath();
        String url = host + path;

        return url;
    }

    /**
     * Gets the URI of the layer header document
     *
     * @param resource
     * @param layerName
     * @return
     * @throws URISyntaxException
     * @throws MalformedURLException
     */
    public static String getHeaderStoragePath(String resource, String layerName, Lang language)
            throws MalformedURLException, URISyntaxException {
        return "/header/" + getDocumentStoragePath(resource, layerName, language);
    }

    public static String getContentStoragePath(String resource, String layerName, Lang language)
            throws MalformedURLException, URISyntaxException {
        return "/content/" + getDocumentStoragePath(resource, layerName, language);
    }

    public static String getContentGraphUri(String baseUrl, String resource, String layerName, Lang language)
            throws MalformedURLException, URISyntaxException {
        return baseUrl + "/g/content/" + getDocumentStoragePath(resource, layerName, language);
    }

    public static String getHeaderGraphUri(String baseUrl, String resource, String layerName)
            throws MalformedURLException, URISyntaxException {
        return baseUrl + "/g/header/" + getDocumentStoragePath(resource, layerName, Lang.JSONLD);
    }

    public static UserInfo getUserInfo(UserDatabaseManager userDatabaseManager,
            HttpServletRequest request) throws ValidationException {

        Object sub = request.getAttribute("sub");

        if (sub == null) {
            throw new ValidationException("sub zero.");
        }

        UserInfo userInfo = userDatabaseManager.getUserInfoBySub(sub.toString());

        if (userInfo == null || userInfo.getUsername().isEmpty()) {
            throw new ValidationException("User null or username missing");
        }

        return userInfo;
    }

    public static String getDocumentStoragePath(String resource, String layerName,
            Lang language) throws MalformedURLException, URISyntaxException {
        // Replace # and %23 with /
        String normalizedResource = resource.replace("#", "/").replace("%23", "/");

        // Ensure no double slashes at the end, normalize consecutive slashes
        normalizedResource = normalizedResource.replaceAll("/+", "/");

        // Get the file extension from the language
        String extension = language.getFileExtensions().getFirst();

        // Get the resource URI fragments
        String databusResourceURIFragments = MossUtils.getMossDocumentUriFragments(normalizedResource);

        // Construct the final path
        String resultPath = databusResourceURIFragments + "/" + layerName + "." + extension;

        // Ensure no double slashes at the end
        resultPath = resultPath.replaceAll("/+", "/");

        // Remove the final slash if it's the last character
        if (resultPath.endsWith("/")) {
            resultPath = resultPath.substring(0, resultPath.length() - 1);
        }

        if (resultPath.startsWith("/")) {
            resultPath = resultPath.substring(1);
        }

        return resultPath;
    }

    public static String getPropertyValue(Model model, Resource resource, String propertyURI) {
        // Get the statement corresponding to the property URI from the resource
        Statement statement = resource.getProperty(model.createProperty(propertyURI));

        // Check if the statement exists and if the object is a resource (not a literal)
        if (statement != null && statement.getObject().isResource()) {
            // Return the URI of the resource object
            return statement.getObject().asResource().getURI();
        }

        // Return null if the property is not found or the object is not a resource
        return null;
    }

    public static String readToString(File configFile) {
        StringBuilder configString = new StringBuilder();
        try (BufferedReader reader = new BufferedReader(new FileReader(configFile))) {
            String line;
            while ((line = reader.readLine()) != null) {
                configString.append(line).append("\n"); // Preserve line breaks
            }
        } catch (IOException e) {

        }

        return configString.toString();
    }

    public static Lang getContentTypeLang(HttpServletRequest req) throws ValidationException {
        String contentTypeHeader = req.getContentType();
        ContentType contentType = ContentType.create(contentTypeHeader);

        if (contentType == null) {
            throw new ValidationException("Unknown Content Type: " + req.getContentType());
        }

        Lang language = RDFLanguages.contentTypeToLang(contentType);

        if (language == null) {
            throw new ValidationException("Unknown RDF format for content type " + contentType);
        }

        return language;
    }

    private record MediaRange(String type, double quality) {
    }

    /**
     * Returns the RDF language the client prefers, or defaultLang if it names none.
     * The Accept header can list several media ranges, e.g. "text/turtle, application/ld+json;q=0.5".
     * They are tried by q-value (then by position); "*&#47;*" selects defaultLang.
     */
    public static Lang getAcceptLang(HttpServletRequest req, Lang defaultLang) {
        String acceptHeader = req.getHeader(Constants.HTTP_HEADER_ACCEPT);

        if (acceptHeader == null || acceptHeader.isBlank()) {
            return defaultLang;
        }

        List<MediaRange> ranges = new ArrayList<>();
        for (String part : acceptHeader.split(",")) {
            String[] params = part.split(";");
            String type = params[0].trim().toLowerCase(Locale.ROOT);
            double quality = 1.0;
            for (int i = 1; i < params.length; i++) {
                String param = params[i].trim();
                if (param.toLowerCase(Locale.ROOT).startsWith("q=")) {
                    try {
                        quality = Double.parseDouble(param.substring(2).trim());
                    } catch (NumberFormatException e) {
                        // ignore a malformed q-value
                    }
                }
            }
            if (!type.isEmpty() && quality > 0) {
                ranges.add(new MediaRange(type, quality));
            }
        }

        // List.sort is stable, so ranges with equal q keep their order
        ranges.sort(Comparator.comparingDouble(MediaRange::quality).reversed());

        for (MediaRange range : ranges) {
            if (range.type().equals("*/*")) {
                return defaultLang;
            }
            Lang lang = RDFLanguages.contentTypeToLang(range.type());
            if (lang != null) {
                return lang;
            }
        }
        return defaultLang;
    }

    public static String uriToName(String uri) {

        if (uri == null) {
            return null;
        }

        int lastSlashIndex = uri.lastIndexOf("/");

        // Ensure there is a valid slash and return the substring after it
        if (lastSlashIndex != -1 && lastSlashIndex < uri.length() - 1) {
            return uri.substring(lastSlashIndex + 1);
        }

        // Return an empty string or handle cases where no slash is found
        return uri;
    }

   

    public static String navigateUp(String requestURI) {
        if (requestURI == null || requestURI.isBlank()) {
            return "/";
        }
        String trimmed = requestURI.endsWith("/") ? requestURI.substring(0, requestURI.length() - 1) : requestURI;
        int lastSlash = trimmed.lastIndexOf('/');
        if (lastSlash <= 0) {
            return "/";
        }
        return trimmed.substring(0, lastSlash);
    }

}
