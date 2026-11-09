# شرح الملف: يتأكد أن ملخص التنظيف لا يجمع الوقت المتوازي مرتين، ولا ينسب القياسات القديمة إلى الخادم بلا دليل.
import unittest
from summarize_cleanup import summarize


class CleanupSummaryTest(unittest.TestCase):
    def test_legacy_timings_cannot_invent_phase_or_wall_time(self):
        result = summarize([{"endpoint": "Stores", "milliseconds": 20000, "removed": True}])
        self.assertIsNone(result["measuredCleanupOccupiedSeconds"])
        self.assertEqual(result["legacyRecordsWithoutPhaseBreakdown"], 1)
        self.assertEqual(result["phaseSeconds"], {})
        self.assertEqual(result["summedRecordSeconds"], 20)

    def test_overlapping_cleanup_uses_union_instead_of_summed_duration(self):
        rows = [
            {"endpoint": "Items", "milliseconds": 10000, "removed": True,
             "startedAt": "2026-11-06T10:00:00Z", "finishedAt": "2026-11-06T10:00:10Z",
             "phaseMilliseconds": {"read": 5000, "dispatch.read": 3000}, "calls": {"read": 2}},
            {"endpoint": "Accounts", "milliseconds": 10000, "removed": False,
             "startedAt": "2026-11-06T10:00:05Z", "finishedAt": "2026-11-06T10:00:15Z",
             "phaseMilliseconds": {"read": 5000, "dispatch.read": 4000}, "calls": {"read": 3}},
        ]
        result = summarize(rows)
        self.assertEqual(result["measuredCleanupOccupiedSeconds"], 15)
        self.assertEqual(result["summedRecordSeconds"], 20)
        self.assertEqual(result["calls"]["read"], 5)
        self.assertEqual(result["phaseSeconds"]["read"], 10)
        self.assertEqual(result["phaseSeconds"]["dispatch.read"], 7)
        self.assertEqual(result["detailedRecords"], 2)

    def test_empty_evidence_has_no_claimed_wall_time(self):
        result = summarize([])
        self.assertEqual(result["records"], 0)
        self.assertIsNone(result["measuredCleanupOccupiedSeconds"])


if __name__ == "__main__":
    unittest.main()
