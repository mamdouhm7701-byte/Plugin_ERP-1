package SuiteSupport;

import org.json.JSONObject;

record StudioRunOptions(
        boolean sendMail,
        boolean recordVideo,
        String rerunSource,
        String paginationScope,
        boolean shareSalesBrowseData) {
    static final StudioRunOptions DEFAULT = new StudioRunOptions(false, false, "", "case", false);

    StudioRunOptions {
        if (!"case".equals(paginationScope) && !"class".equals(paginationScope))
            throw new IllegalArgumentException("اختار نطاق بيانات Pagination صالح");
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
                input.optBoolean("shareSalesBrowseData"));
    }

    JSONObject json() {
        return new JSONObject()
                .put("sendMail", sendMail)
                .put("recordVideo", recordVideo)
                .put("rerunSource", rerunSource)
                .put("paginationScope", paginationScope)
                .put("shareSalesBrowseData", shareSalesBrowseData);
    }
}
