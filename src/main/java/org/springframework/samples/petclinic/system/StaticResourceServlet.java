package org.springframework.samples.petclinic.system;

import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLConnection;

import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

/**
 * Serves the static files that jars hold in {@code META-INF/resources} (the PetClinic stylesheet and image, the Lumo
 * stylesheet), as a servlet container does for the jars of a web application. Like Vaadin's static file server:
 * cached for an hour, then checked with {@code If-Modified-Since}. It reads them from the class path, so it also
 * works in a native image, which has no jars.
 */
public class StaticResourceServlet extends HttpServlet {

    private static final long STARTED = System.currentTimeMillis() / 1000 * 1000;

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response) throws IOException {
        String path = request.getServletPath() + (request.getPathInfo() == null ? "" : request.getPathInfo());
        URL resource = path.contains("..") ? null
                : getClass().getClassLoader().getResource("META-INF/resources" + path);
        if (resource == null) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }
        URLConnection connection = resource.openConnection();
        long lastModified = connection.getLastModified() > 0 ? connection.getLastModified() / 1000 * 1000 : STARTED;
        response.setHeader("Cache-Control", "max-age=3600");
        response.setDateHeader("Last-Modified", lastModified);
        long since = request.getDateHeader("If-Modified-Since");
        if (since >= lastModified) {
            response.setStatus(HttpServletResponse.SC_NOT_MODIFIED);
            return;
        }
        String type = getServletContext().getMimeType(path);
        response.setContentType(type == null ? "application/octet-stream" : type);
        if (type != null && (type.startsWith("text/") || type.endsWith("+xml"))) {
            response.setCharacterEncoding("UTF-8");
        }
        try (InputStream in = connection.getInputStream()) {
            in.transferTo(response.getOutputStream());
        }
    }
}
