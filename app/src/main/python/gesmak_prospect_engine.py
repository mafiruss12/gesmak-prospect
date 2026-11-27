# -*- coding: utf-8 -*-
"""
GESMAK PROSPECT — Moteur métier Python embarqué (Chaquopy)
KEVIN TECH PRO (AKOH Ago Armand Kevin)

Fonctions principales :
1. calculate_offer() : grille tarifaire officielle, commissions, bonus M3, acompte Option B
2. calculate_roi_savings() : estimation des pertes évitées & rentabilité pour le client
3. normalize_ci_phone() & check_duplicate_local() : normalisation CI + Haversine GPS anti-doublon
4. generate_client_contract_text() & generate_client_contract_html() : contrats imprimables/WhatsApp
5. generate_commissions_csv() : export comptable Direction pour paiements Wave
"""

import csv
import io
import json
import math
import re
from datetime import datetime, timedelta
from difflib import SequenceMatcher
from html import escape


SERVICE_CATALOG = {
    "maquis": "Maquis",
    "bar": "Bar / Lounge",
    "restaurant": "Restaurant / Cuisine",
    "hotel": "Hôtel / Chambres",
    "piscine": "Piscine",
    "spa": "Spa / Bien-être",
    "jeux": "Jeux & Divertissement",
    "boutique": "Boutique / Supérette",
    "depot": "Dépôt / Grossiste",
    "location": "Location événementiel",
}

TIERS = [
    {
        "min_services": 1,
        "max_services": 1,
        "code": "essentiel_1",
        "label": "Essentiel (1 service)",
        "plan_tier": "starter",
        "initial_fee": 25000,
        "monthly_fee": 10000,
        "commission_activation": 5000,
        "loyalty_bonus_m3": 2000,
    },
    {
        "min_services": 2,
        "max_services": 2,
        "code": "duo_2",
        "label": "Duo (2 services)",
        "plan_tier": "pro",
        "initial_fee": 35000,
        "monthly_fee": 15000,
        "commission_activation": 9000,
        "loyalty_bonus_m3": 3000,
    },
    {
        "min_services": 3,
        "max_services": 3,
        "code": "multi_3",
        "label": "Multi-Activités (3 services)",
        "plan_tier": "pro",
        "initial_fee": 55000,
        "monthly_fee": 22000,
        "commission_activation": 12000,
        "loyalty_bonus_m3": 4000,
    },
    {
        "min_services": 4,
        "max_services": 99,
        "code": "complexe_4plus",
        "label": "Complexe / Hôtel+ (4 services et +)",
        "plan_tier": "business",
        "initial_fee": 85000,
        "monthly_fee": 32000,
        "commission_activation": 16000,
        "loyalty_bonus_m3": 5000,
    },
]

OPTION_B_DEPOSIT = 10000
TRIAL_DAYS = 14


def _parse_json_or_obj(data, default):
    if data is None:
        return default
    if isinstance(data, str):
        txt = data.strip()
        if not txt:
            return default
        return json.loads(txt)
    return data


def calculate_offer(selected_services_json="[]", trial_option="A", months=1):
    """Calcule la formule exacte, l'acompte Option B et les commissions."""
    raw = _parse_json_or_obj(selected_services_json, [])
    services = [str(s).strip().lower() for s in raw if str(s).strip()]
    # Dédoublonner tout en préservant l'ordre
    unique_services = list(dict.fromkeys(services))
    count = max(1, len(unique_services))
    months_int = max(1, int(months or 1))
    opt = "B" if str(trial_option).strip().upper() == "B" else "A"

    tier = TIERS[-1]
    for t in TIERS:
        if t["min_services"] <= count <= t["max_services"]:
            tier = t
            break

    initial_fee = tier["initial_fee"]
    monthly_fee = tier["monthly_fee"]
    deposit_today = OPTION_B_DEPOSIT if opt == "B" else 0
    balance_initial_after_trial = max(0, initial_fee - deposit_today)
    total_due_at_activation = balance_initial_after_trial + (monthly_fee * months_int)
    total_gross = initial_fee + (monthly_fee * months_int)

    result = {
        "services": unique_services,
        "services_labels": [SERVICE_CATALOG.get(s, s.capitalize()) for s in unique_services],
        "services_count": count,
        "tier_code": tier["code"],
        "tier_label": tier["label"],
        "plan_tier": tier["plan_tier"],
        "trial_days": TRIAL_DAYS,
        "trial_option": opt,
        "initial_fee_fcfa": initial_fee,
        "monthly_fee_fcfa": monthly_fee,
        "deposit_today_fcfa": deposit_today,
        "balance_initial_after_trial_fcfa": balance_initial_after_trial,
        "months": months_int,
        "total_due_at_activation_fcfa": total_due_at_activation,
        "total_gross_fcfa": total_gross,
        "commission_activation_fcfa": tier["commission_activation"],
        "loyalty_bonus_m3_fcfa": tier["loyalty_bonus_m3"],
        "total_potential_commission_fcfa": tier["commission_activation"] + tier["loyalty_bonus_m3"],
    }
    return json.dumps(result, ensure_ascii=False)


def calculate_roi_savings(
    avg_daily_revenue_fcfa=120000,
    leakage_pct=5.0,
    monthly_fee_fcfa=15000,
):
    """Calcule les pertes évitées estimées par mois (oublis caisse/cahier/stock) vs abonnement."""
    daily_rev = max(0, float(avg_daily_revenue_fcfa or 0))
    leak = max(0.5, min(25.0, float(leakage_pct or 5.0)))
    monthly_rev = daily_rev * 30.0
    estimated_monthly_loss = int(round(monthly_rev * (leak / 100.0)))
    fee = max(1000, int(monthly_fee_fcfa or 15000))
    net_gain = estimated_monthly_loss - fee
    payback_days = round((fee / max(1.0, estimated_monthly_loss / 30.0)), 1)
    roi_multiplier = round(estimated_monthly_loss / fee, 1)

    return json.dumps({
        "monthly_revenue_fcfa": int(round(monthly_rev)),
        "leakage_pct": leak,
        "estimated_monthly_loss_fcfa": estimated_monthly_loss,
        "monthly_fee_fcfa": fee,
        "estimated_net_gain_fcfa": net_gain,
        "payback_days": payback_days,
        "roi_multiplier": roi_multiplier,
    }, ensure_ascii=False)


def normalize_ci_phone(phone):
    """Normalise un numéro ivoirien à 10 chiffres (ex: +225 07 11 16 36 61 -> 0711163661)."""
    digits = re.sub(r"\D+", "", str(phone or ""))
    if not digits:
        return ""
    if digits.startswith("00"):
        digits = digits[2:]
    if digits.startswith("225") and len(digits) >= 12:
        digits = digits[3:]
    if len(digits) == 9:
        digits = "0" + digits
    return digits


def haversine_meters(lat1, lon1, lat2, lon2):
    r = 6371000.0
    p1 = math.radians(lat1)
    p2 = math.radians(lat2)
    dp = math.radians(lat2 - lat1)
    dl = math.radians(lon2 - lon1)
    a = math.sin(dp / 2.0) ** 2 + math.cos(p1) * math.cos(p2) * math.sin(dl / 2.0) ** 2
    return 2.0 * r * math.atan2(math.sqrt(a), math.sqrt(1.0 - a))


def check_duplicate_local(new_prospect_json, existing_prospects_json="[]"):
    """Détecte les doublons potentiels par téléphone normalisé, nom similaire ou GPS (< 50 m)."""
    new_p = _parse_json_or_obj(new_prospect_json, {})
    existing = _parse_json_or_obj(existing_prospects_json, [])

    norm_new = normalize_ci_phone(new_p.get("phone", ""))
    name_new = re.sub(r"\s+", " ", str(new_p.get("establishment_name", "")).strip().lower())
    lat_new = new_p.get("latitude")
    lon_new = new_p.get("longitude")
    new_id = str(new_p.get("id", ""))

    matches = []
    for row in existing:
        if new_id and str(row.get("id", "")) == new_id:
            continue
        if str(row.get("status", "")) == "expire":
            continue
        reasons = []
        norm_row = row.get("normalized_phone") or normalize_ci_phone(row.get("phone", ""))
        if norm_new and norm_row and norm_new == norm_row:
            reasons.append("Même numéro de téléphone")

        name_row = re.sub(r"\s+", " ", str(row.get("establishment_name", "")).strip().lower())
        if name_new and name_row:
            ratio = SequenceMatcher(None, name_new, name_row).ratio()
            if ratio >= 0.85:
                reasons.append(f"Nom très proche ({int(ratio * 100)}%)")

        if lat_new is not None and lon_new is not None and row.get("latitude") is not None and row.get("longitude") is not None:
            try:
                dist = haversine_meters(float(lat_new), float(lon_new), float(row["latitude"]), float(row["longitude"]))
                if dist <= 50.0:
                    reasons.append(f"Même emplacement GPS ({int(dist)} m)")
            except (TypeError, ValueError):
                pass

        if reasons:
            matches.append({
                "id": row.get("id", ""),
                "establishment_name": row.get("establishment_name", ""),
                "manager_name": row.get("manager_name", ""),
                "phone": row.get("phone", ""),
                "status": row.get("status", ""),
                "reasons": reasons,
            })

    return json.dumps({
        "normalized_phone": norm_new,
        "has_duplicate": len(matches) > 0,
        "matches": matches[:5],
    }, ensure_ascii=False)


def _fmt_fcfa(amount):
    val = int(round(float(amount or 0)))
    return f"{val:,}".replace(",", " ") + " F CFA"


def generate_client_contract_text(prospect_json, offer_json, commercial_json="{}"):
    """Génère le contrat client GESMAK prêt à partager sur WhatsApp."""
    p = _parse_json_or_obj(prospect_json, {})
    o = _parse_json_or_obj(offer_json, {})
    c = _parse_json_or_obj(commercial_json, {})

    now = datetime.now()
    end_trial = now + timedelta(days=TRIAL_DAYS)
    services_labels = o.get("services_labels") or [SERVICE_CATALOG.get(s, s) for s in p.get("business_types", ["maquis"])]
    opt = o.get("trial_option") or p.get("trial_option") or "A"

    return "\n".join([
        "CONTRAT D'ADHÉSION & D'ESSAI — GESMAK",
        "KEVIN TECH PRO — Votre informatique sous contrôle",
        "Support / WhatsApp officiel : 05 02 01 20 11 / 07 11 16 36 61",
        "----------------------------------------",
        f"Établissement : {p.get('establishment_name', '-')}",
        f"Responsable : {p.get('manager_name', '-')}",
        f"Téléphone : {p.get('phone', '-')}",
        f"Commune / Quartier : {p.get('commune', '-')} {p.get('quartier', '')}".strip(),
        f"Commercial KTP : {c.get('full_name', '-')}",
        "----------------------------------------",
        f"Services activés ({len(services_labels)}) : {', '.join(services_labels)}",
        f"Formule retenue : {o.get('tier_label', '-')}",
        f"Frais initiaux (1 fois) : {_fmt_fcfa(o.get('initial_fee_fcfa', 25000))}",
        f"Abonnement mensuel : {_fmt_fcfa(o.get('monthly_fee_fcfa', 10000))}/mois",
        f"Option d'essai (14 jours) : Option {opt} — " + (
            "Acompte technique 10 000 F CFA (100% déduit des frais initiaux)"
            if opt == "B" else "Essai guidé à distance (0 F au démarrage)"
        ),
        f"Période d'essai : du {now.strftime('%d/%m/%Y')} au {end_trial.strftime('%d/%m/%Y')}",
        f"Solde à l'activation (Frais initiaux + M1) : {_fmt_fcfa(o.get('total_due_at_activation_fcfa', 35000))}",
        "----------------------------------------",
        "SÉCURITÉ PAIEMENT : Réglez uniquement sur le compte Wave officiel de KEVIN TECH PRO et envoyez la capture sur WhatsApp au 05 02 01 20 11 / 07 11 16 36 61. Aucun paiement en espèces ou sur compte personnel d'un commercial n'est reconnu.",
        "Signé numériquement via GESMAK PROSPECT.",
    ])


def generate_client_contract_html(prospect_json, offer_json, commercial_json="{}", signature_b64=""):
    """Génère le contrat client officiel en HTML A4 imprimable / exportable en PDF."""
    p = _parse_json_or_obj(prospect_json, {})
    o = _parse_json_or_obj(offer_json, {})
    c = _parse_json_or_obj(commercial_json, {})

    now = datetime.now()
    end_trial = now + timedelta(days=TRIAL_DAYS)
    services_labels = o.get("services_labels") or [SERVICE_CATALOG.get(s, s) for s in p.get("business_types", ["maquis"])]
    opt = o.get("trial_option") or p.get("trial_option") or "A"

    sig_html = (
        f'<img src="data:image/png;base64,{signature_b64}" style="max-height:85px;border-bottom:1px solid #334155;" />'
        if signature_b64
        else '<div style="height:60px;border-bottom:1px dashed #64748b;"></div>'
    )

    opt_desc = (
        "Option B — Installation complète sur site Jour 1 (Acompte 10 000 F CFA 100% déductible des frais initiaux)"
        if opt == "B"
        else "Option A — Essai guidé à distance (0 F CFA au démarrage)"
    )

    return f"""<!DOCTYPE html>
<html lang="fr">
<head>
<meta charset="utf-8" />
<style>
  body {{ font-family: Arial, sans-serif; color: #0f172a; margin: 24px; line-height: 1.45; font-size: 12px; }}
  .head {{ display: flex; justify-content: space-between; border-bottom: 3px solid #059669; padding-bottom: 10px; margin-bottom: 14px; }}
  .title {{ font-size: 18px; font-weight: bold; color: #064e3b; }}
  .sub {{ font-size: 11px; color: #475569; }}
  .box {{ border: 1px solid #cbd5e1; border-radius: 6px; padding: 10px 12px; margin-bottom: 12px; background: #f8fafc; }}
  .h {{ font-weight: bold; color: #065f46; margin-bottom: 6px; text-transform: uppercase; font-size: 11px; }}
  table {{ width: 100%; border-collapse: collapse; margin-top: 6px; }}
  td, th {{ border: 1px solid #cbd5e1; padding: 6px 8px; text-align: left; }}
  th {{ background: #ecfdf5; }}
  .warn {{ background: #fffbeb; border: 1px solid #f59e0b; padding: 8px 10px; border-radius: 6px; font-size: 11px; }}
  .sigs {{ display: flex; justify-content: space-between; margin-top: 20px; gap: 24px; }}
  .sig-col {{ width: 48%; }}
</style>
</head>
<body>
  <div class="head">
    <div>
      <div class="title">CONTRAT D'ADHÉSION — GESMAK</div>
      <div class="sub">KEVIN TECH PRO • Votre informatique sous contrôle • AKOH Ago Armand Kevin</div>
    </div>
    <div style="text-align:right;font-size:11px;">
      <div><strong>Date :</strong> {now.strftime('%d/%m/%Y')}</div>
      <div><strong>Support :</strong> 05 02 01 20 11 / 07 11 16 36 61</div>
    </div>
  </div>

  <div class="box">
    <div class="h">Identification des parties</div>
    <div><strong>Prestataire :</strong> KEVIN TECH PRO (Éditeur de GESMAK)</div>
    <div><strong>Client / Établissement :</strong> {escape(str(p.get('establishment_name', '-')))}</div>
    <div><strong>Responsable :</strong> {escape(str(p.get('manager_name', '-')))} — <strong>Tél :</strong> {escape(str(p.get('phone', '-')))}</div>
    <div><strong>Localisation :</strong> {escape(str(p.get('commune', '-')))} {escape(str(p.get('quartier', '') or ''))}</div>
    <div><strong>Commercial accompagnateur :</strong> {escape(str(c.get('full_name', '-')))}</div>
  </div>

  <div class="box">
    <div class="h">Services souscrits & Tarification</div>
    <div><strong>Activités activées ({len(services_labels)}) :</strong> {escape(', '.join(services_labels))}</div>
    <table>
      <tr><th>Formule</th><th>Frais initiaux</th><th>Mensualité</th><th>Option Essai (14 jours)</th></tr>
      <tr>
        <td>{escape(str(o.get('tier_label', '-')))}</td>
        <td>{_fmt_fcfa(o.get('initial_fee_fcfa', 25000))}</td>
        <td>{_fmt_fcfa(o.get('monthly_fee_fcfa', 10000))} / mois</td>
        <td>{escape(opt_desc)}</td>
      </tr>
    </table>
    <div style="margin-top:8px;">
      <strong>Essai :</strong> du {now.strftime('%d/%m/%Y')} au {end_trial.strftime('%d/%m/%Y')} •
      <strong>Solde à l'activation (Frais initiaux restants + Mois 1) :</strong> {_fmt_fcfa(o.get('total_due_at_activation_fcfa', 35000))}
    </div>
  </div>

  <div class="warn">
    <strong>RÈGLE OFFICIELLE DE PAIEMENT :</strong> Tout règlement doit être effectué exclusivement sur le compte Wave officiel de KEVIN TECH PRO avec transmission de la capture au WhatsApp support (05 02 01 20 11 / 07 11 16 36 61). Aucun paiement en espèces ou sur un compte personnel d'un commercial n'est reconnu. À l'expiration des 14 jours d'essai sans règlement confirmé, l'accès passe automatiquement en consultation seule.
  </div>

  <div class="sigs">
    <div class="sig-col">
      <div><strong>Pour KEVIN TECH PRO – GESMAK</strong></div>
      <div style="margin-top:8px;">AKOH Ago Armand Kevin</div>
      <div style="color:#059669;font-size:11px;margin-top:16px;">Validé numériquement via GESMAK PROSPECT</div>
    </div>
    <div class="sig-col">
      <div><strong>Pour le Client (« Lu et approuvé »)</strong></div>
      <div style="margin-top:6px;">{sig_html}</div>
      <div style="font-size:11px;margin-top:4px;">{escape(str(p.get('manager_name', '')))}</div>
    </div>
  </div>
</body>
</html>"""


def generate_commissions_csv(commissions_json="[]", leads_json="[]", agents_json="[]"):
    """Génère un export CSV (UTF-8 BOM, séparateur ;) pour le suivi comptable Direction."""
    comms = _parse_json_or_obj(commissions_json, [])
    leads = {str(l.get("id")): l for l in _parse_json_or_obj(leads_json, [])}
    agents = {str(a.get("id")): a for a in _parse_json_or_obj(agents_json, [])}

    buf = io.StringIO()
    buf.write("﻿")
    writer = csv.writer(buf, delimiter=";")
    writer.writerow(["Date", "Commercial", "Tel_Wave_Commercial", "Etablissement", "Type", "Montant_FCFA", "Statut", "Ref_Wave_Versement"])
    for c in comms:
        ag = agents.get(str(c.get("agent_id")), {})
        ld = leads.get(str(c.get("lead_id")), {})
        writer.writerow([
            str(c.get("created_at", ""))[:10],
            ag.get("full_name", "-"),
            ag.get("wave_phone") or ag.get("phone", "-"),
            ld.get("establishment_name", "-"),
            c.get("kind", "activation"),
            c.get("amount_fcfa", 0),
            c.get("status", "pending_validation"),
            c.get("wave_payout_ref", ""),
        ])
    return buf.getvalue()
