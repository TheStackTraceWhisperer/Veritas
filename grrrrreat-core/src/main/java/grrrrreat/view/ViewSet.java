package grrrrreat.view;

import grrrrreat.model.Model;
import grrrrreat.view.style.Theme;

import java.util.Collection;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Container holding the projected {@link ResolvedView}s, named {@link Theme}s, and source {@link Model}.
 */
public record ViewSet(
        Model model,
        Map<String, Theme> themes,
        Map<String, ResolvedView> views
) {
    public ViewSet {
        Objects.requireNonNull(model, "model must not be null");
        themes = Collections.unmodifiableMap(new LinkedHashMap<>(themes == null ? Map.of() : themes));
        views = Collections.unmodifiableMap(new LinkedHashMap<>(views == null ? Map.of() : views));
    }

    public ResolvedView get(String key) {
        ResolvedView view = views.get(key);
        if (view == null) {
            throw new NoSuchElementException("Unknown view key: '" + key + "' (available: " + views.keySet() + ")");
        }
        return view;
    }

    public Optional<ResolvedView> find(String key) {
        return Optional.ofNullable(views.get(key));
    }

    public Collection<ResolvedView> all() {
        return views.values();
    }

    public Set<String> keys() {
        return views.keySet();
    }

    public Map<String, ResolvedView> asMap() {
        return views;
    }
}
