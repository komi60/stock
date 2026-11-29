"""위젯용 보유 종목 소스.

증권사 계좌에서 보유 종목을 직접 읽어 온다 (읽기 전용, 주문 없음).
- manual : config/holdings.yaml 에 직접 적은 종목
- kis    : 한국투자증권 Open API (국내 + 해외 잔고)
- toss   : 토스증권 Open API

모든 소스는 같은 모양의 dict 목록을 돌려준다:
    {"symbol": Yahoo 심볼, "name": str, "qty": float,
     "avg_price": float | None, "source": str}
국내 6자리 코드는 "005930.KR" 처럼 .KR 로 표시하고, 실제 .KS/.KQ 는 시세 단계에서 판별한다.
"""

from __future__ import annotations

import time
from typing import Any

from loguru import logger

# 증권사 잔고 조회는 자주 바뀌지 않고 호출 제한이 있으므로 캐시
HOLDINGS_TTL_SECONDS = 60

# 해외 거래소 코드 → Yahoo 심볼 접미사
_EXCHANGE_SUFFIX = {
    # 미국
    "NASD": "", "NAS": "", "NYSE": "", "NYS": "", "AMEX": "", "AMS": "",
    "BAQ": "", "BAY": "", "BAA": "",
    # 홍콩/중국/일본/베트남
    "SEHK": ".HK", "HKS": ".HK",
    "SHAA": ".SS", "SHS": ".SS",
    "SZAA": ".SZ", "SZS": ".SZ",
    "TKSE": ".T", "TSE": ".T",
    "HASE": ".HN", "HNX": ".HN", "VNSE": ".VN", "HSX": ".VN",
}


def to_yahoo_symbol(code: str, exchange: str | None = None) -> str:
    """증권사 종목코드를 Yahoo 심볼로 바꾼다."""
    code = code.strip().upper()
    if exchange is None or exchange.upper() in ("KRX", "KOSPI", "KOSDAQ", "KR"):
        if code.isdigit() and len(code) == 6:
            if exchange and exchange.upper() == "KOSPI":
                return f"{code}.KS"
            if exchange and exchange.upper() == "KOSDAQ":
                return f"{code}.KQ"
            return f"{code}.KR"
        return code
    suffix = _EXCHANGE_SUFFIX.get(exchange.upper(), "")
    if suffix == ".HK" and code.isdigit():
        code = code.lstrip("0").zfill(4)
    return code + suffix


def merge_holdings(items: list[dict[str, Any]]) -> list[dict[str, Any]]:
    """여러 계좌에 같은 종목이 있으면 수량 합산, 평단은 가중평균."""
    merged: dict[str, dict[str, Any]] = {}
    for h in items:
        key = h["symbol"]
        if key not in merged:
            merged[key] = dict(h)
            continue
        m = merged[key]
        q1, q2 = m["qty"], h["qty"]
        a1, a2 = m.get("avg_price"), h.get("avg_price")
        if a1 and a2 and q1 + q2:
            m["avg_price"] = (a1 * q1 + a2 * q2) / (q1 + q2)
        else:
            m["avg_price"] = a1 or a2
        m["qty"] = q1 + q2
        if h["source"] not in m["source"].split("+"):
            m["source"] = f'{m["source"]}+{h["source"]}'
    return list(merged.values())


def manual_holdings(cfg: dict[str, Any]) -> list[dict[str, Any]]:
    out = []
    for h in cfg.get("holdings") or []:
        if not h.get("symbol"):
            continue
        out.append({
            "symbol": str(h["symbol"]).upper(),
            "name": h.get("name") or str(h["symbol"]),
            "qty": float(h.get("qty", 0)),
            "avg_price": float(h["avg_price"]) if h.get("avg_price") else None,
            "source": "manual",
        })
    return out


class CachedSource:
    """잔고 조회 결과를 TTL 동안 재사용. 실패하면 직전 결과를 돌려준다."""

    name = "base"

    def __init__(self) -> None:
        self._cache: tuple[float, list[dict[str, Any]]] | None = None
        self.last_error: str | None = None

    async def _fetch(self) -> list[dict[str, Any]]:
        raise NotImplementedError

    async def get(self) -> list[dict[str, Any]]:
        now = time.time()
        if self._cache and now - self._cache[0] < HOLDINGS_TTL_SECONDS:
            return self._cache[1]
        try:
            items = await self._fetch()
            self._cache = (now, items)
            self.last_error = None
            return items
        except Exception as e:
            self.last_error = f"{type(e).__name__}: {e}"
            logger.warning(f"[holdings:{self.name}] 잔고 조회 실패: {self.last_error}")
            return self._cache[1] if self._cache else []


# ─── 한국투자증권 ─────────────────────────────────────────────

# 실전: NASD = 미국 전체. 모의: NASD/NYSE/AMEX 를 따로 조회해야 함.
_KIS_OVERSEAS_REAL = [("NASD", "USD"), ("SEHK", "HKD"), ("SHAA", "CNY"), ("SZAA", "CNY"),
                      ("TKSE", "JPY"), ("HASE", "VND"), ("VNSE", "VND")]
_KIS_OVERSEAS_PAPER = [("NASD", "USD"), ("NYSE", "USD"), ("AMEX", "USD")]


def parse_kis_overseas_rows(rows: list[dict[str, Any]]) -> list[dict[str, Any]]:
    """TTTS3012R output1 → 공통 형식."""
    out = []
    for r in rows:
        qty = float(r.get("ovrs_cblc_qty") or 0)
        code = (r.get("ovrs_pdno") or "").strip()
        if qty <= 0 or not code:
            continue
        avg = float(r.get("pchs_avg_pric") or 0) or None
        out.append({
            "symbol": to_yahoo_symbol(code, r.get("ovrs_excg_cd") or "NASD"),
            "name": (r.get("ovrs_item_name") or code).strip(),
            "qty": qty,
            "avg_price": avg,
            "source": "kis",
        })
    return out


class KISHoldingsSource(CachedSource):
    name = "kis"

    def __init__(self) -> None:
        super().__init__()
        from broker.kis_api import KISClient
        from core.config import KISConfig, _load_vault_to_env
        _load_vault_to_env()  # /setup 에서 저장한 암호화 키 → 환경변수
        self.config = KISConfig()
        self.client = KISClient(self.config)
        self._connected = False

    @property
    def configured(self) -> bool:
        return bool(self.config.app_key and self.config.app_secret and self.config.account_no)

    def _account(self) -> dict[str, str]:
        acct = self.config.account_no.replace("-", "")
        return {"CANO": acct[:8], "ACNT_PRDT_CD": acct[8:] or self.config.account_prod_code}

    async def _fetch(self) -> list[dict[str, Any]]:
        if not self.configured:
            raise RuntimeError("KIS_APP_KEY / KIS_APP_SECRET / KIS_ACCOUNT_NO 미설정 (/setup 에서 입력)")
        if not self._connected:
            await self.client.connect()
            self._connected = True

        items: list[dict[str, Any]] = []
        for p in await self.client.get_balance():  # 국내
            items.append({
                "symbol": to_yahoo_symbol(p.ticker),
                "name": p.name or p.ticker,
                "qty": float(p.quantity),
                "avg_price": p.avg_price or None,
                "source": "kis",
            })

        tr_id = "VTTS3012R" if self.config.is_paper else "TTTS3012R"
        markets = _KIS_OVERSEAS_PAPER if self.config.is_paper else _KIS_OVERSEAS_REAL
        for excg, crcy in markets:
            fk = nk = ""
            seen: dict[str, dict[str, Any]] = {}
            for _ in range(10):  # 연속조회
                params = {**self._account(), "OVRS_EXCG_CD": excg, "TR_CRCY_CD": crcy,
                          "CTX_AREA_FK200": fk, "CTX_AREA_NK200": nk}
                data = await self.client._get(
                    "/uapi/overseas-stock/v1/trading/inquire-balance", tr_id, params)
                new = [h for h in parse_kis_overseas_rows(data.get("output1") or [])
                       if h["symbol"] not in seen]
                for h in new:  # 같은 페이지가 반복돼도 수량이 두 번 더해지지 않게
                    seen[h["symbol"]] = h
                fk = (data.get("ctx_area_fk200") or "").strip()
                nk = (data.get("ctx_area_nk200") or "").strip()
                if not nk or not new:
                    break
            items += seen.values()
        return merge_holdings(items)


# ─── 토스증권 ─────────────────────────────────────────────────
# 문서: https://developers.tossinvest.com (llms.txt → openapi-docs)
# - 인증: OAuth2 client_credentials (refresh token 없음, 만료 시 재발급)
# - 클라이언트당 유효 토큰 1개: 새로 발급하면 이전 토큰은 즉시 무효
# - 허용 IP 에 등록된 곳에서만 호출 가능 (WTS 설정 > Open API > 허용 IP 관리)
# - 키에 읽기 전용 권한이 없다 → 이 코드는 계좌 목록/보유 종목 조회만 호출한다.

TOSS_BASE_URL = "https://openapi.tossinvest.com"


def parse_toss_holdings(result: dict[str, Any]) -> list[dict[str, Any]]:
    """GET /api/v1/holdings 의 result → 공통 형식. (국내·미국 주식만 제공됨)"""
    out = []
    for it in result.get("items") or []:
        qty = float(it.get("quantity") or 0)
        code = str(it.get("symbol") or "").strip()
        if qty <= 0 or not code:
            continue
        avg = float(it.get("averagePurchasePrice") or 0) or None
        is_kr = code.isdigit() and len(code) == 6
        out.append({
            "symbol": to_yahoo_symbol(code) if is_kr else code.upper(),
            "name": it.get("name") or code,
            "qty": qty,
            "avg_price": avg,
            "source": "toss",
        })
    return out


class TossHoldingsSource(CachedSource):
    name = "toss"

    def __init__(self) -> None:
        super().__init__()
        import os
        self.client_id = os.getenv("TOSS_CLIENT_ID", "")
        self.client_secret = os.getenv("TOSS_CLIENT_SECRET", "")
        # 특정 계좌만 보고 싶으면 accountSeq 를 쉼표로 (비우면 전체 계좌)
        self.account_filter = [a.strip() for a in os.getenv("TOSS_ACCOUNT_SEQ", "").split(",") if a.strip()]
        self._token = ""
        self._token_expires = 0.0
        self._accounts: list[str] | None = None

    async def _get_token(self, client: Any, force: bool = False) -> str:
        if self._token and not force and time.time() < self._token_expires - 300:
            return self._token
        resp = await client.post(
            f"{TOSS_BASE_URL}/oauth2/token",
            data={"grant_type": "client_credentials",
                  "client_id": self.client_id, "client_secret": self.client_secret},
        )
        if resp.status_code == 403:
            raise RuntimeError("토스 허용 IP 에 이 서버 IP 가 없습니다 (WTS 설정 > Open API > 허용 IP 관리)")
        resp.raise_for_status()
        data = resp.json()
        self._token = data["access_token"]
        self._token_expires = time.time() + float(data.get("expires_in") or 3600)
        return self._token

    async def _api(self, client: Any, path: str, account: str | None = None) -> Any:
        for attempt in (0, 1):
            headers = {"Authorization": f"Bearer {await self._get_token(client, force=attempt == 1)}"}
            if account:
                headers["X-Tossinvest-Account"] = account
            resp = await client.get(f"{TOSS_BASE_URL}{path}", headers=headers)
            if resp.status_code == 401 and attempt == 0:
                continue  # 만료/폐기된 토큰 → 한 번 재발급
            if resp.status_code >= 400:
                try:
                    err = resp.json().get("error", {})
                    raise RuntimeError(f"{resp.status_code} {err.get('code')}: {err.get('message')}")
                except ValueError:
                    resp.raise_for_status()
            return resp.json()["result"]

    async def _fetch(self) -> list[dict[str, Any]]:
        if not (self.client_id and self.client_secret):
            raise RuntimeError("TOSS_CLIENT_ID / TOSS_CLIENT_SECRET 미설정 (config/.env)")
        import httpx
        async with httpx.AsyncClient(timeout=10.0) as client:
            if self._accounts is None:  # 계좌 목록은 1회/초 제한 → 한 번만 조회
                accounts = await self._api(client, "/api/v1/accounts")
                seqs = [str(a["accountSeq"]) for a in accounts
                        if a.get("accountType", "BROKERAGE") == "BROKERAGE"]
                self._accounts = [s for s in seqs if not self.account_filter or s in self.account_filter]
            items: list[dict[str, Any]] = []
            for seq in self._accounts:
                items += parse_toss_holdings(await self._api(client, "/api/v1/holdings", seq))
        return merge_holdings(items)


# ─── 소스 생성 ────────────────────────────────────────────────

def build_sources(names: list[str]) -> list[CachedSource]:
    registry = {"kis": KISHoldingsSource, "toss": TossHoldingsSource}
    sources = []
    for n in names:
        cls = registry.get(n)
        if cls is None:
            logger.warning(f"[holdings] 알 수 없는 소스: {n}")
            continue
        sources.append(cls())
    return sources
