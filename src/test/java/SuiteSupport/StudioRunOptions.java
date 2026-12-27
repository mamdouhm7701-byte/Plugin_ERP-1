package SuiteSupport;

import org.json.JSONObject;

record StudioRunOptions(
        boolean sendMail,
        boolean recordVideo,
        String rerunSource,
        String paginationScope,
        boolean shareSalesBrowseData,
        boolean customLoginUrl,
        String masterBrowseScope,
        String purchaseFilterScope,
        boolean parallelActivityMasters,
        String rerunMethods,
        boolean cleanUpTestData) {
    static final StudioRunOptions DEFAULT =
            new StudioRunOptions(false, false, "", "case", true, false);

    StudioRunOptions(
            boolean sendMail,
            boolean recordVideo,
            String rerunSource,
            String paginationScope,
            boolean shareSalesBrowseData,
            boolean customLoginUrl) {
        this(
                sendMail,
                recordVideo,
                rerunSource,
                paginationScope,
                shareSalesBrowseData,
                customLoginUrl,
                "class",
                "case",
                false,
                "",
                true);
    }

    StudioRunOptions {
        if (!"case".equals(paginationScope) && !"class".equals(paginationScope))
            throw new IllegalArgumentException("اختار نطاق بيانات Pagination صالح");
        if (!java.util.Set.of("case", "class").contains(masterBrowseScope)
                || !java.util.Set.of("case", "class").contains(purchaseFilterScope))
            throw new IllegalArgumentException(
                    "اختار نطاق مشاركة صالح للبيانات الأساسية والمشتريات");
        if (!rerunSource.isEmpty()
                && !rerunSource.matches("[a-f0-9]{8}-(?:[a-f0-9]{4}-){3}[a-f0-9]{12}"))
            throw new IllegalArgumentException("اختار تشغيل محفوظ لإعادة المشاكل");
    }

    static StudioRunOptions from(JSONObject input) {
        return new StudioRunOptions(
                input.optBoolean("sendMail"),
                input.optBoolean("recordVideo"),
                input.optString("rerunSource"),
                input.optString("paginationScope", "case"),
                input.optBoolean("shareSalesBrowseData", !"github".equals(input.optString("mode"))),
                !input.optString("loginUrl").isBlank(),
                input.optString("masterBrowseScope", "class"),
                input.optString("purchaseFilterScope", "case"),
                input.optBoolean("parallelActivityMasters"),
                input.optJSONArray("rerunMethods") == null
                                || input.getJSONArray("rerunMethods").isEmpty()
                        ? ""
                        : input.getJSONArray("rerunMethods").toString(),
                input.optBoolean("cleanUpTestData", true));
    }

    java.util.Map<String, Object> sharingSettings() {
        return Plugin_ERP.Util.FixtureSharingSettings.studioSnapshot(
                shareSalesBrowseData,
                paginationScope,
                masterBrowseScope,
                purchaseFilterScope,
                parallelActivityMasters);
    }

    JSONObject json() {
        return new JSONObject()
                .put("sharingSettingsVersion", Plugin_ERP.Util.FixtureSharingSettings.VERSION)
                .put("sendMail", sendMail)
                .put("recordVideo", recordVideo)
                .put("rerunSource", rerunSource)
                .put("paginationScope", paginationScope)
                .put("shareSalesBrowseData", shareSalesBrowseData)
                .put("customLoginUrl", customLoginUrl)
                .put("masterBrowseScope", masterBrowseScope)
                .put("purchaseFilterScope", purchaseFilterScope)
                .put("parallelActivityMasters", parallelActivityMasters)
                .put("cleanUpTestData", cleanUpTestData)
                .put(
                        "rerunMethods",
                        rerunMethods.isBlank()
                                ? new org.json.JSONArray()
                                : new org.json.JSONArray(rerunMethods));
    }
}
