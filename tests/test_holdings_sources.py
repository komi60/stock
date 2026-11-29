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
