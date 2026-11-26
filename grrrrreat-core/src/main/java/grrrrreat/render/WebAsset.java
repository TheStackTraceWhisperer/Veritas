package grrrrreat.render;

import java.util.Objects;

/**
 * Browser asset (CDN script, CDN stylesheet, inline JS, or inline CSS) required by an {@link HtmlViewer}.
 */
public record WebAsset(Kind kind, String value) {

    public enum Kind {
        CDN_SCRIPT,
        CDN_STYLESHEET,
        INLINE_SCRIPT,
        INLINE_STYLESHEET
    }

    public WebAsset {
        Objects.requireNonNull(kind, "kind must not be null");
        Objects.requireNonNull(value, "value must not be null");
    }

    public static WebAsset cdnScript(String url) {
        return new WebAsset(Kind.CDN_SCRIPT, url);
    }

    public static WebAsset cdnStylesheet(String url) {
        return new WebAsset(Kind.CDN_STYLESHEET, url);
    }

    public static WebAsset inlineScript(String script) {
        return new WebAsset(Kind.INLINE_SCRIPT, script);
    }

    public static WebAsset inlineStylesheet(String stylesheet) {
        return new WebAsset(Kind.INLINE_STYLESHEET, stylesheet);
    }

    public String toHtmlTag() {
        return switch (kind) {
            case CDN_SCRIPT -> "<script src=\"" + escapeAttribute(value) + "\"></script>";
            case CDN_STYLESHEET -> "<link rel=\"stylesheet\" href=\"" + escapeAttribute(value) + "\"/>";
            case INLINE_SCRIPT -> "<script>\n" + value.replace("</script", "<\\/script") + "\n</script>";
            case INLINE_STYLESHEET -> "<style>\n" + value.replace("</style", "<\\/style") + "\n</style>";
        };
    }

    private static String escapeAttribute(String text) {
        return text.replace("&", "&amp;")
                .replace("\"", "&quot;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }
}
