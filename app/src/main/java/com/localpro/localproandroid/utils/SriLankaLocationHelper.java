package com.localpro.localproandroid.utils;

import android.content.Context;

import com.localpro.localproandroid.models.ServiceCitySelection;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads Sri Lankan district-to-cities data from assets and manages city selection serialization/rules.
 */
public final class SriLankaLocationHelper {

    public static final String ASSET_CITIES_JSON = "sri_lanka_cities.json";
    public static final String PREFIX_HEADER = "HEADER::";
    public static final String PREFIX_WHOLE = "WHOLE::";
    public static final String PREFIX_CITY = "CITY::";

    private static Map<String, List<String>> cachedCitiesByDistrict;

    private SriLankaLocationHelper() {}

    public static synchronized Map<String, List<String>> getCitiesByDistrict(Context context) {
        if (cachedCitiesByDistrict != null) {
            return cachedCitiesByDistrict;
        }
        if (context == null) {
            return Collections.emptyMap();
        }
        try (InputStream is = context.getApplicationContext().getAssets().open(ASSET_CITIES_JSON);
             BufferedReader reader = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                sb.append(line);
            }
            cachedCitiesByDistrict = parseCitiesJson(sb.toString());
            return cachedCitiesByDistrict;
        } catch (Exception e) {
            return Collections.emptyMap();
        }
    }

    public static Map<String, List<String>> parseCitiesJson(String json) {
        Map<String, List<String>> result = new LinkedHashMap<>();
        if (json == null || json.trim().isEmpty()) {
            return result;
        }
        try {
            JSONObject obj = new JSONObject(json);
            Iterator<String> keys = obj.keys();
            while (keys.hasNext()) {
                String district = keys.next();
                JSONArray arr = obj.optJSONArray(district);
                List<String> cities = new ArrayList<>();
                if (arr != null) {
                    for (int i = 0; i < arr.length(); i++) {
                        String city = arr.optString(i, "").trim();
                        if (!city.isEmpty()) {
                            cities.add(city);
                        }
                    }
                }
                result.put(district, Collections.unmodifiableList(cities));
            }
        } catch (Exception ignored) {}
        return Collections.unmodifiableMap(result);
    }

    public static String encodeWholeDistrictValue(String district) {
        return PREFIX_WHOLE + district;
    }

    public static String encodeCityValue(String district, String city) {
        return PREFIX_CITY + district + "::" + city;
    }

    /**
     * Converts existing ServiceCitySelection list into MultiSelectBottomSheet selected keys.
     */
    public static List<String> toOptionValues(List<ServiceCitySelection> selections) {
        List<String> values = new ArrayList<>();
        if (selections == null) {
            return values;
        }
        for (ServiceCitySelection entry : selections) {
            if (entry == null || entry.getDistrict().isEmpty()) continue;
            if (entry.isWholeDistrict()) {
                values.add(encodeWholeDistrictValue(entry.getDistrict()));
            } else {
                for (String city : entry.getCities()) {
                    if (city != null && !city.trim().isEmpty()) {
                        values.add(encodeCityValue(entry.getDistrict(), city.trim()));
                    }
                }
            }
        }
        return values;
    }

    /**
     * Converts checked MultiSelectBottomSheet keys back into ordered ServiceCitySelection items per district.
     */
    public static List<ServiceCitySelection> fromOptionValues(List<String> selectedDistricts,
                                                            List<String> checkedOptionValues) {
        if (selectedDistricts == null || selectedDistricts.isEmpty() || checkedOptionValues == null) {
            return new ArrayList<>();
        }
        Map<String, Boolean> wholeMap = new HashMap<>();
        Map<String, List<String>> cityMap = new LinkedHashMap<>();

        for (String val : checkedOptionValues) {
            if (val == null) continue;
            if (val.startsWith(PREFIX_WHOLE)) {
                String district = val.substring(PREFIX_WHOLE.length());
                wholeMap.put(district, true);
                cityMap.remove(district);
            } else if (val.startsWith(PREFIX_CITY)) {
                String remainder = val.substring(PREFIX_CITY.length());
                int sep = remainder.indexOf("::");
                if (sep > 0 && sep + 2 < remainder.length()) {
                    String district = remainder.substring(0, sep);
                    String city = remainder.substring(sep + 2);
                    if (!Boolean.TRUE.equals(wholeMap.get(district))) {
                        cityMap.computeIfAbsent(district, k -> new ArrayList<>());
                        if (!cityMap.get(district).contains(city)) {
                            cityMap.get(district).add(city);
                        }
                    }
                }
            }
        }

        List<ServiceCitySelection> result = new ArrayList<>();
        for (String district : selectedDistricts) {
            if (Boolean.TRUE.equals(wholeMap.get(district))) {
                result.add(new ServiceCitySelection(district, true, Collections.emptyList()));
            } else {
                List<String> cities = cityMap.get(district);
                if (cities != null && !cities.isEmpty()) {
                    result.add(new ServiceCitySelection(district, false, cities));
                }
            }
        }
        return result;
    }

    /**
     * Prunes city selections when districts are added/removed.
     */
    public static List<ServiceCitySelection> syncWithDistricts(List<String> selectedDistricts,
                                                               List<ServiceCitySelection> current) {
        List<ServiceCitySelection> synced = new ArrayList<>();
        if (selectedDistricts == null || selectedDistricts.isEmpty() || current == null) {
            return synced;
        }
        for (String district : selectedDistricts) {
            for (ServiceCitySelection item : current) {
                if (item != null && district.equalsIgnoreCase(item.getDistrict())) {
                    if (item.isWholeDistrict() || !item.getCities().isEmpty()) {
                        synced.add(new ServiceCitySelection(district, item.isWholeDistrict(), item.getCities()));
                    }
                    break;
                }
            }
        }
        return synced;
    }

    /**
     * Returns true when every selected district has either Whole district or at least one city chosen.
     */
    public static boolean hasCompleteCoverage(List<String> selectedDistricts,
                                              List<ServiceCitySelection> selections) {
        if (selectedDistricts == null || selectedDistricts.isEmpty()) {
            return true;
        }
        if (selections == null) {
            return false;
        }
        for (String district : selectedDistricts) {
            boolean covered = false;
            for (ServiceCitySelection item : selections) {
                if (item != null && district.equalsIgnoreCase(item.getDistrict())) {
                    if (item.isWholeDistrict() || !item.getCities().isEmpty()) {
                        covered = true;
                        break;
                    }
                }
            }
            if (!covered) {
                return false;
            }
        }
        return true;
    }

    public static String serializeSelections(List<ServiceCitySelection> selections) {
        JSONArray array = new JSONArray();
        if (selections != null) {
            for (ServiceCitySelection item : selections) {
                if (item == null || item.getDistrict().isEmpty()) continue;
                try {
                    JSONObject obj = new JSONObject();
                    obj.put("district", item.getDistrict());
                    obj.put("wholeDistrict", item.isWholeDistrict());
                    JSONArray citiesArr = new JSONArray();
                    if (!item.isWholeDistrict()) {
                        for (String c : item.getCities()) {
                            if (c != null && !c.trim().isEmpty()) {
                                citiesArr.put(c.trim());
                            }
                        }
                    }
                    obj.put("cities", citiesArr);
                    array.put(obj);
                } catch (Exception ignored) {}
            }
        }
        return array.toString();
    }

    public static List<ServiceCitySelection> deserializeSelections(String json) {
        List<ServiceCitySelection> list = new ArrayList<>();
        if (json == null || json.trim().isEmpty()) {
            return list;
        }
        try {
            JSONArray array = new JSONArray(json);
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.optJSONObject(i);
                if (obj == null) continue;
                String district = obj.optString("district", "").trim();
                boolean wholeDistrict = obj.optBoolean("wholeDistrict", false);
                List<String> cities = new ArrayList<>();
                JSONArray citiesArr = obj.optJSONArray("cities");
                if (!wholeDistrict && citiesArr != null) {
                    for (int j = 0; j < citiesArr.length(); j++) {
                        String city = citiesArr.optString(j, "").trim();
                        if (!city.isEmpty()) {
                            cities.add(city);
                        }
                    }
                }
                if (!district.isEmpty() && (wholeDistrict || !cities.isEmpty())) {
                    list.add(new ServiceCitySelection(district, wholeDistrict, cities));
                }
            }
        } catch (Exception ignored) {}
        return list;
    }
}
