"""증권사 보유 종목 소스 파싱/병합 테스트 (네트워크·API 키 불필요)."""

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))

from broker.holdings_sources import (
    merge_holdings, parse_kis_overseas_rows, to_yahoo_symbol,
)


def test_to_yahoo_symbol():
    assert to_yahoo_symbol("005930") == "005930.KR"
    assert to_yahoo_symbol("005930", "KOSPI") == "005930.KS"
    assert to_yahoo_symbol("247540", "KOSDAQ") == "247540.KQ"
    assert to_yahoo_symbol("aapl", "NASD") == "AAPL"
    assert to_yahoo_symbol("00700", "SEHK") == "0700.HK"
    assert to_yahoo_symbol("7203", "TKSE") == "7203.T"


def test_parse_kis_overseas_rows_skips_empty():
    rows = [
        {"ovrs_pdno": "NVDA", "ovrs_item_name": "엔비디아", "ovrs_cblc_qty": "12",
         "pchs_avg_pric": "120.5", "ovrs_excg_cd": "NASD"},
        {"ovrs_pdno": "TSLA", "ovrs_cblc_qty": "0", "pchs_avg_pric": "300", "ovrs_excg_cd": "NASD"},
    ]
    out = parse_kis_overseas_rows(rows)
    assert len(out) == 1
    assert out[0] == {"symbol": "NVDA", "name": "엔비디아", "qty": 12.0,
                      "avg_price": 120.5, "source": "kis"}


def test_merge_holdings_weighted_avg():
    merged = merge_holdings([
        {"symbol": "AAPL", "name": "애플", "qty": 10, "avg_price": 100, "source": "kis"},
        {"symbol": "AAPL", "name": "애플", "qty": 30, "avg_price": 200, "source": "toss"},
    ])
    assert len(merged) == 1
    assert merged[0]["qty"] == 40
    assert merged[0]["avg_price"] == 175
    assert merged[0]["source"] == "kis+toss"


def test_parse_toss_holdings():
    from broker.holdings_sources import parse_toss_holdings
    result = {"items": [
        {"symbol": "005930", "name": "삼성전자", "quantity": 15, "averagePurchasePrice": 61000},
        {"symbol": "aapl", "name": "애플", "quantity": "2.5", "averagePurchasePrice": "190.1"},
        {"symbol": "TSLA", "name": "테슬라", "quantity": 0},
    ]}
    out = parse_toss_holdings(result)
    assert [h["symbol"] for h in out] == ["005930.KR", "AAPL"]
    assert out[1]["qty"] == 2.5 and out[1]["avg_price"] == 190.1


def test_toss_source_flow(monkeypatch):
    """토큰 발급 → 계좌 목록 → 계좌별 보유 종목, 401 이면 토큰 재발급."""
    import asyncio
    import httpx
    from broker import holdings_sources as hs

    monkeypatch.setenv("TOSS_CLIENT_ID", "id")
    monkeypatch.setenv("TOSS_CLIENT_SECRET", "secret")
    calls = {"token": 0, "holdings": 0}

    def handler(req: httpx.Request) -> httpx.Response:
        if req.url.path == "/oauth2/token":
            calls["token"] += 1
            assert b"grant_type=client_credentials" in req.content
            return httpx.Response(200, json={"access_token": f"t{calls['token']}", "expires_in": 86400})
        if req.url.path == "/api/v1/accounts":
            return httpx.Response(200, json={"result": [
                {"accountNo": "1", "accountSeq": 1, "accountType": "BROKERAGE"},
                {"accountNo": "2", "accountSeq": 2, "accountType": "PENSION_SAVINGS"}]})
        if req.url.path == "/api/v1/holdings":
            assert req.headers["X-Tossinvest-Account"] == "1"
            calls["holdings"] += 1
            if calls["holdings"] == 1:
                return httpx.Response(401, json={"error": {"code": "token-revoked"}})
            assert req.headers["Authorization"] == "Bearer t2"
            return httpx.Response(200, json={"result": {"items": [
                {"symbol": "NVDA", "name": "엔비디아", "quantity": 3, "averagePurchasePrice": 100}]}})
        return httpx.Response(404)

    real_client = httpx.AsyncClient
    monkeypatch.setattr(httpx, "AsyncClient",
                        lambda **kw: real_client(transport=httpx.MockTransport(handler), **kw))
    src = hs.TossHoldingsSource()
    items = asyncio.run(src.get())
    assert src.last_error is None
    assert items == [{"symbol": "NVDA", "name": "엔비디아", "qty": 3.0, "avg_price": 100.0, "source": "toss"}]
    assert calls["token"] == 2
