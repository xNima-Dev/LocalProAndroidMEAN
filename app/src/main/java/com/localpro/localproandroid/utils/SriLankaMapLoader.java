package com.localpro.localproandroid.utils;

import android.content.Context;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Loads normalized Sri Lanka district polygons from assets and provides
 * pure-Java point-in-polygon and snap-radius hit-testing.
 */
public final class SriLankaMapLoader {

    public static final String ASSET_DISTRICTS_MAP_JSON = "sri_lanka_districts_map.json";

    public static final class DistrictFeature {
        public final String name;
        public final float minX;
        public final float minY;
        public final float maxX;
        public final float maxY;
        public final float labelX;
        public final float labelY;
        public final List<float[]> polygons;

        public DistrictFeature(String name,
                               float minX,
                               float minY,
                               float maxX,
                               float maxY,
                               float labelX,
                               float labelY,
                               List<float[]> polygons) {
            this.name = name;
            this.minX = minX;
            this.minY = minY;
            this.maxX = maxX;
            this.maxY = maxY;
            this.labelX = labelX;
            this.labelY = labelY;
            this.polygons = Collections.unmodifiableList(polygons);
        }
    }

    public static final class MapData {
        public final String source;
        public final String license;
        public final float width;
        public final float height;
        public final List<DistrictFeature> districts;

        public MapData(String source,
                       String license,
                       float width,
                       float height,
                       List<DistrictFeature> districts) {
            this.source = source;
            this.license = license;
            this.width = width;
            this.height = height;
            this.districts = Collections.unmodifiableList(districts);
        }

        public DistrictFeature findByName(String name) {
            if (name == null) return null;
            for (DistrictFeature d : districts) {
                if (name.equalsIgnoreCase(d.name)) {
                    return d;
                }
            }
            return null;
        }
    }

    private static MapData cachedMapData;

    private SriLankaMapLoader() {}

    public static synchronized MapData loadFromAssets(Context context) {
        if (cachedMapData != null) {
            return cachedMapData;
        }
        if (context == null) {
            return null;
        }
        try (InputStream is = context.getApplicationContext().getAssets().open(ASSET_DISTRICTS_MAP_JSON);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            cachedMapData = parseJson(sb.toString());
            return cachedMapData;
        } catch (Exception e) {
            return null;
        }
    }

    public static MapData parseJson(String json) {
        if (json == null || json.trim().isEmpty()) {
            return null;
        }
        try {
            JsonObject root = new Gson().fromJson(json, JsonObject.class);
            if (root == null) {
                return null;
            }
            String source = root.has("source") ? root.get("source").getAsString() : "";
            String license = root.has("license") ? root.get("license").getAsString() : "";
            float width = root.has("width") ? root.get("width").getAsFloat() : 1000f;
            float height = root.has("height") ? root.get("height").getAsFloat() : 1775f;
            if (!root.has("districts") || !root.get("districts").isJsonArray()) {
                return null;
            }

            JsonArray districtsArr = root.getAsJsonArray("districts");
            List<DistrictFeature> features = new ArrayList<>(districtsArr.size());
            for (int i = 0; i < districtsArr.size(); i++) {
                if (!districtsArr.get(i).isJsonObject()) continue;
                JsonObject obj = districtsArr.get(i).getAsJsonObject();
                String name = obj.has("name") ? obj.get("name").getAsString().trim() : "";
                JsonArray boundsArr = obj.has("bounds") && obj.get("bounds").isJsonArray()
                        ? obj.getAsJsonArray("bounds") : null;
                JsonArray labelArr = obj.has("label") && obj.get("label").isJsonArray()
                        ? obj.getAsJsonArray("label") : null;
                JsonArray polysArr = obj.has("polygons") && obj.get("polygons").isJsonArray()
                        ? obj.getAsJsonArray("polygons") : null;
                if (name.isEmpty() || boundsArr == null || boundsArr.size() < 4
                        || labelArr == null || labelArr.size() < 2 || polysArr == null) {
                    continue;
                }

                List<float[]> polys = new ArrayList<>(polysArr.size());
                for (int p = 0; p < polysArr.size(); p++) {
                    if (!polysArr.get(p).isJsonArray()) continue;
                    JsonArray ringArr = polysArr.get(p).getAsJsonArray();
                    if (ringArr.size() < 6) continue;
                    float[] coords = new float[ringArr.size()];
                    for (int k = 0; k < ringArr.size(); k++) {
                        coords[k] = ringArr.get(k).getAsFloat();
                    }
                    polys.add(coords);
                }

                if (!polys.isEmpty()) {
                    features.add(new DistrictFeature(
                            name,
                            boundsArr.get(0).getAsFloat(),
                            boundsArr.get(1).getAsFloat(),
                            boundsArr.get(2).getAsFloat(),
                            boundsArr.get(3).getAsFloat(),
                            labelArr.get(0).getAsFloat(),
                            labelArr.get(1).getAsFloat(),
                            polys
                    ));
                }
            }
            return new MapData(source, license, width, height, features);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * Finds the district containing (mx, my) via ray-casting point-in-polygon,
     * falling back to the nearest district boundary within snapRadiusMapUnits for tiny districts.
     */
    public static DistrictFeature findDistrictAtPoint(MapData mapData,
                                                      float mx,
                                                      float my,
                                                      float snapRadiusMapUnits) {
        if (mapData == null || mapData.districts.isEmpty()) {
            return null;
        }

        // Exact hit check first
        for (DistrictFeature feature : mapData.districts) {
            if (mx < feature.minX || mx > feature.maxX || my < feature.minY || my > feature.maxY) {
                continue;
            }
            for (float[] ring : feature.polygons) {
                if (isPointInPolygon(mx, my, ring)) {
                    return feature;
                }
            }
        }

        if (snapRadiusMapUnits <= 0f) {
            return null;
        }

        // Snap fallback for tiny districts / narrow coastlines
        float bestDistSq = snapRadiusMapUnits * snapRadiusMapUnits;
        DistrictFeature bestFeature = null;

        for (DistrictFeature feature : mapData.districts) {
            if (mx < feature.minX - snapRadiusMapUnits
                    || mx > feature.maxX + snapRadiusMapUnits
                    || my < feature.minY - snapRadiusMapUnits
                    || my > feature.maxY + snapRadiusMapUnits) {
                continue;
            }
            for (float[] ring : feature.polygons) {
                int count = ring.length / 2;
                if (count < 2) continue;
                for (int i = 0; i < count; i++) {
                    int next = (i + 1) % count;
                    float dSq = distSqPointToSegment(
                            mx, my,
                            ring[2 * i], ring[2 * i + 1],
                            ring[2 * next], ring[2 * next + 1]
                    );
                    if (dSq <= bestDistSq) {
                        bestDistSq = dSq;
                        bestFeature = feature;
                    }
                }
            }
        }
        return bestFeature;
    }

    /**
     * Standard even-odd ray-casting point-in-polygon check on packed [x0,y0, x1,y1, ...] ring.
     */
    public static boolean isPointInPolygon(float x, float y, float[] ring) {
        if (ring == null || ring.length < 6) {
            return false;
        }
        boolean inside = false;
        int count = ring.length / 2;
        int j = count - 1;
        for (int i = 0; i < count; i++) {
            float xi = ring[2 * i];
            float yi = ring[2 * i + 1];
            float xj = ring[2 * j];
            float yj = ring[2 * j + 1];

            boolean intersects = ((yi > y) != (yj > y))
                    && (x < (xj - xi) * (y - yi) / ((yj - yi) != 0f ? (yj - yi) : 1e-6f) + xi);
            if (intersects) {
                inside = !inside;
            }
            j = i;
        }
        return inside;
    }

    private static float distSqPointToSegment(float px, float py,
                                              float ax, float ay,
                                              float bx, float by) {
        float dx = bx - ax;
        float dy = by - ay;
        if (dx == 0f && dy == 0f) {
            float ex = px - ax;
            float ey = py - ay;
            return ex * ex + ey * ey;
        }
        float t = ((px - ax) * dx + (py - ay) * dy) / (dx * dx + dy * dy);
        t = Math.max(0f, Math.min(1f, t));
        float projX = ax + t * dx;
        float projY = ay + t * dy;
        float rx = px - projX;
        float ry = py - projY;
        return rx * rx + ry * ry;
    }
}
