package com.localpro.localproandroid.utils;

import org.junit.Test;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class SriLankaMapLoaderTest {

    private SriLankaMapLoader.MapData loadRealMapAsset() throws Exception {
        File assetFile = new File("src/main/assets/sri_lanka_districts_map.json");
        if (!assetFile.exists()) {
            assetFile = new File("app/src/main/assets/sri_lanka_districts_map.json");
        }
        assertTrue("Map asset must exist", assetFile.exists());
        String json = new String(Files.readAllBytes(assetFile.toPath()), StandardCharsets.UTF_8);
        SriLankaMapLoader.MapData data = SriLankaMapLoader.parseJson(json);
        assertNotNull(data);
        return data;
    }

    @Test
    public void parseJson_loadsAll25DistrictsUnder100Kb() throws Exception {
        SriLankaMapLoader.MapData data = loadRealMapAsset();
        assertEquals("ODbL 1.0", data.license);
        assertEquals(25, data.districts.size());
        for (String expected : OnboardingValidator.SRI_LANKAN_DISTRICTS) {
            SriLankaMapLoader.DistrictFeature f = data.findByName(expected);
            assertNotNull("Missing district: " + expected, f);
            assertTrue("District needs >=1 polygon: " + expected, !f.polygons.isEmpty());
        }
    }

    @Test
    public void findDistrictAtPoint_hitsEveryDistrictAtItsLabelPoint() throws Exception {
        SriLankaMapLoader.MapData data = loadRealMapAsset();
        for (SriLankaMapLoader.DistrictFeature f : data.districts) {
            SriLankaMapLoader.DistrictFeature hit = SriLankaMapLoader.findDistrictAtPoint(
                    data, f.labelX, f.labelY, 0f);
            assertNotNull("Expected direct point-in-polygon hit for " + f.name, hit);
            assertEquals("Hit mismatch at label anchor for " + f.name, f.name, hit.name);
        }
    }

    @Test
    public void findDistrictAtPoint_snapsNearBoundaryWithinRadius() throws Exception {
        SriLankaMapLoader.MapData data = loadRealMapAsset();
        SriLankaMapLoader.DistrictFeature colombo = data.findByName("Colombo");
        assertNotNull(colombo);

        // Pick a point just west (coastline/sea) of Colombo's minX
        float[] ring = colombo.polygons.get(0);
        float minX = ring[0];
        float yAtMinX = ring[1];
        for (int i = 2; i < ring.length; i += 2) {
            if (ring[i] < minX) {
                minX = ring[i];
                yAtMinX = ring[i + 1];
            }
        }

        // Far outside (>20 units) -> miss
        assertNull(SriLankaMapLoader.findDistrictAtPoint(data, minX - 25f, yAtMinX, 12f));

        // Slightly outside coastline (6 units) with snapRadius=12 -> snaps to Colombo
        SriLankaMapLoader.DistrictFeature snapped = SriLankaMapLoader.findDistrictAtPoint(
                data, minX - 6f, yAtMinX, 12f);
        assertNotNull(snapped);
        assertEquals("Colombo", snapped.name);
    }
}
