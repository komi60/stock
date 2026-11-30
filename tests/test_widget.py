"""보유 종목 위젯 계산 로직 테스트 (네트워크 불필요)."""

import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).parent.parent))

from modules.dashboard.widget import build_rows, load_holdings_config, parse_chart_meta


def test_parse_chart_meta_change_pct():
    q = parse_chart_meta({"regularMarketPrice": 110.0, "chartPreviousClose": 100.0, "currency": "USD"})
    assert q["currency"] == "USD"
    assert abs(q["change_pct"] - 10.0) < 1e-9


def test_build_rows_converts_to_krw():
    holdings = [
        {"symbol": "AAPL", "name": "애플", "qty": 2, "avg_price": 100},
        {"symbol": "005930.KS", "name": "삼성전자", "qty": 10},
    ]
    quotes = {
        "AAPL": {"price": 110.0, "prev_close": 100.0, "change_pct": 10.0, "currency": "USD"},
        "005930.KS": {"price": 70000.0, "prev_close": 70000.0, "change_pct": 0.0, "currency": "KRW"},
    }
    rows = build_rows(holdings, quotes, {"KRW": 1.0, "USD": 1400.0})
    aapl, sec = rows
    assert aapl["value_krw"] == 110.0 * 2 * 1400.0
    assert aapl["day_pl_krw"] == 10.0 * 2 * 1400.0
    assert abs(aapl["return_pct"] - 10.0) < 1e-9
    assert sec["value_krw"] == 700000.0
    assert sec["return_pct"] is None


def test_example_config_loads():
    cfg = load_holdings_config()
    assert cfg["holdings"]
    assert all("symbol" in h for h in cfg["holdings"])


def test_kr_symbol_rejects_wrong_market(monkeypatch):
    """247540 은 코스닥: .KS 로 붙인 가짜(MUTUALFUND) 시세를 쓰면 안 된다."""
    import asyncio
    from modules.dashboard import widget

    fake = {
        "247540.KS": {"price": 194000.0, "prev_close": 1.0, "currency": "KRW",
                      "exchange": "KOE", "type": "MUTUALFUND"},
        "247540.KQ": {"price": 92000.0, "prev_close": 90000.0, "currency": "KRW",
                      "exchange": "KOE", "type": "EQUITY"},
    }

    async def fake_fetch(client, symbol):
        return fake[symbol]

    monkeypatch.setattr(widget, "fetch_quote", fake_fetch)
    widget._kr_market.clear()
    q = asyncio.run(widget.fetch_quote_kr(None, "247540.KR"))
    assert q["price"] == 92000.0
    assert widget._kr_market["247540"] == ".KQ"
