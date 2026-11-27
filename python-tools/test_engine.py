import json
import os
import sys
import unittest

sys.path.insert(0, os.path.join(os.path.dirname(__file__), "..", "app", "src", "main", "python"))
import gesmak_prospect_engine as eng


class TestGesmakProspectEngine(unittest.TestCase):
    def test_offer_tiers_and_option_b(self):
        o1 = json.loads(eng.calculate_offer(json.dumps(["maquis"]), "A", 1))
        self.assertEqual(o1["initial_fee_fcfa"], 25000)
        self.assertEqual(o1["monthly_fee_fcfa"], 10000)
        self.assertEqual(o1["commission_activation_fcfa"], 5000)
        self.assertEqual(o1["loyalty_bonus_m3_fcfa"], 2000)
        self.assertEqual(o1["total_due_at_activation_fcfa"], 35000)

        o2 = json.loads(eng.calculate_offer(json.dumps(["maquis", "bar"]), "B", 1))
        self.assertEqual(o2["initial_fee_fcfa"], 35000)
        self.assertEqual(o2["monthly_fee_fcfa"], 15000)
        self.assertEqual(o2["deposit_today_fcfa"], 10000)
        self.assertEqual(o2["balance_initial_after_trial_fcfa"], 25000)
        self.assertEqual(o2["total_due_at_activation_fcfa"], 40000)
        self.assertEqual(o2["commission_activation_fcfa"], 9000)

        o3 = json.loads(eng.calculate_offer(json.dumps(["maquis", "bar", "hotel"]), "A", 1))
        self.assertEqual(o3["initial_fee_fcfa"], 55000)
        self.assertEqual(o3["monthly_fee_fcfa"], 22000)
        self.assertEqual(o3["commission_activation_fcfa"], 12000)

        o4 = json.loads(eng.calculate_offer(json.dumps(["maquis", "bar", "restaurant", "hotel"]), "A", 1))
        self.assertEqual(o4["initial_fee_fcfa"], 85000)
        self.assertEqual(o4["monthly_fee_fcfa"], 32000)
        self.assertEqual(o4["commission_activation_fcfa"], 16000)
        self.assertEqual(o4["loyalty_bonus_m3_fcfa"], 5000)

    def test_phone_normalization_and_duplicate(self):
        self.assertEqual(eng.normalize_ci_phone("+225 07 11 16 36 61"), "0711163661")
        self.assertEqual(eng.normalize_ci_phone("00225 05-02-01-20-11"), "0502012011")
        existing = [{
            "id": "1",
            "establishment_name": "Maquis Chez Tantie",
            "phone": "0700000001",
            "normalized_phone": "0700000001",
            "latitude": 5.34800,
            "longitude": -4.02700,
            "status": "a_visiter",
        }]
        dup = json.loads(eng.check_duplicate_local(
            {"establishment_name": "Maquis Chez Tanty", "phone": "+225 07 00 00 00 01", "latitude": 5.34805, "longitude": -4.02702},
            existing,
        ))
        self.assertTrue(dup["has_duplicate"])
        self.assertGreaterEqual(len(dup["matches"][0]["reasons"]), 2)

    def test_contract_and_csv(self):
        offer = eng.calculate_offer(["maquis", "hotel"], "B", 1)
        html = eng.generate_client_contract_html(
            {"establishment_name": "Complexe Abidjan", "manager_name": "Kouassi", "phone": "0701020304", "commune": "Cocody"},
            offer,
            {"full_name": "Jean"},
        )
        self.assertIn("Complexe Abidjan", html)
        self.assertIn("05 02 01 20 11", html)
        csv_text = eng.generate_commissions_csv(
            [{"lead_id": "L1", "agent_id": "A1", "amount_fcfa": 9000, "status": "paid", "created_at": "2026-11-27"}],
            [{"id": "L1", "establishment_name": "Complexe Abidjan"}],
            [{"id": "A1", "full_name": "Jean", "wave_phone": "0701020304"}],
        )
        self.assertIn("Complexe Abidjan;activation;9000;paid", csv_text)


if __name__ == "__main__":
    unittest.main()
