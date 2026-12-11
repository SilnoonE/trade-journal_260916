package com.thirteenthapp_stockmemo

import com.thirteenthapp_stockmemo.data.model.Currency
import com.thirteenthapp_stockmemo.data.model.Transaction
import com.thirteenthapp_stockmemo.data.model.TransactionType
import com.thirteenthapp_stockmemo.util.InvestmentCalculatorEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class InvestmentCalculatorEngineTest {

    @Test
    fun averageDownComputesNewAvgPriceAndBreakevenRise() {
        // 60 shares @ 80,000 + 40 shares @ 70,000 => 100 shares @ 76,000
        // Breakeven rise from 70,000 to 76,000 = +8.5714%
        val res = InvestmentCalculatorEngine.calculateAveragePrice(
            currentQty = 60.0,
            currentAvgPrice = 80_000.0,
            addQty = 40.0,
            addPrice = 70_000.0
        )
        assertNotNull(res)
        res!!
        assertTrue(res.isAveragingDown)
        assertEquals(100.0, res.newTotalQuantity, 0.001)
        assertEquals(7_600_000.0, res.newTotalCost, 0.01)
        assertEquals(76_000.0, res.newAvgPrice, 0.01)
        assertEquals(-4_000.0, res.avgPriceDiff, 0.01)
        assertEquals(-5.0, res.avgPriceChangePercent, 0.01)
        assertEquals(8.5714, res.breakevenRisePercent, 0.01)
    }

    @Test
    fun averageUpDetectsAveragingUpAndSafetyMargin() {
        val res = InvestmentCalculatorEngine.calculateAveragePrice(
            currentQty = 10.0,
            currentAvgPrice = 100.0,
            addQty = 10.0,
            addPrice = 140.0
        )
        assertNotNull(res)
        res!!
        assertFalse(res.isAveragingDown)
        assertEquals(120.0, res.newAvgPrice, 0.01)
        // New avg 120 is below current price 140 => -14.29% (safety cushion)
        assertTrue(res.breakevenRisePercent < 0.0)
        assertNull(InvestmentCalculatorEngine.calculateAveragePrice(0.0, 100.0, 5.0, 90.0))
    }

    @Test
    fun targetStopLossDeductsKrFeesAndTaxesAndComputesRiskReward() {
        // 100 shares @ 10,000 = 1,000,000 entry
        // +20% target => 1,200,000 gross; buyFee=150, sellFee=180, tax=2,160 => totalCosts=2,490 => net=197,510
        // -7% stop => 930,000 gross; buyFee=150, sellFee=139.5, tax=1,674 => totalCosts=1,963.5 => net=-71,963.5
        val res = InvestmentCalculatorEngine.calculateTargetStopLoss(
            quantity = 100.0,
            avgPrice = 10_000.0,
            targetGainPercent = 20.0,
            stopLossPercent = 7.0,
            feeRatePercent = 0.015,
            sellTaxRatePercent = 0.18
        )
        assertNotNull(res)
        res!!
        assertEquals(1_000_000.0, res.entryCost, 0.01)
        assertEquals(12_000.0, res.targetScenario.targetPrice, 0.01)
        assertEquals(2_490.0, res.targetScenario.totalCosts, 0.01)
        assertEquals(197_510.0, res.targetScenario.netProfit, 0.01)
        assertEquals(9_300.0, res.stopLossScenario.targetPrice, 0.01)
        assertEquals(-71_963.5, res.stopLossScenario.netProfit, 0.01)
        assertEquals(197_510.0 / 71_963.5, res.riskRewardRatio, 0.01)
    }

    @Test
    fun usCapitalGainsTaxSumsOnlyTargetYearUsdSellsAndAppliesDeduction() {
        val cal2026 = Calendar.getInstance().apply { set(2026, Calendar.OCTOBER, 10, 10, 0, 0) }
        val oct2026 = cal2026.timeInMillis
        val nov2026 = oct2026 + 86_400_000L * 20
        val dec2026 = oct2026 + 86_400_000L * 40
        val cal2025 = Calendar.getInstance().apply { set(2025, Calendar.JUNE, 1, 10, 0, 0) }

        val txs = listOf(
            // KRW trade must be ignored
            Transaction(1, oct2026, TransactionType.BUY, "005930", "삼성전자", 100.0, 50_000.0, currency = Currency.KRW),
            Transaction(2, nov2026, TransactionType.SELL, "005930", "삼성전자", 100.0, 90_000.0, currency = Currency.KRW),
            // 2025 US trade must not be counted in 2026
            Transaction(3, cal2025.timeInMillis, TransactionType.BUY, "MSFT", "마이크로소프트", 10.0, 300.0, currency = Currency.USD, exchangeRate = 1400.0),
            Transaction(4, cal2025.timeInMillis + 86_400_000L, TransactionType.SELL, "MSFT", "마이크로소프트", 10.0, 400.0, currency = Currency.USD, exchangeRate = 1400.0),
            // 2026 US gain: Buy 100 NVDA @ $100 (rate 1400 = 14,000,000), Sell 100 @ $130 (rate 1400 = 18,200,000) => +4,200,000
            Transaction(5, oct2026, TransactionType.BUY, "NVDA", "엔비디아", 100.0, 100.0, currency = Currency.USD, exchangeRate = 1400.0),
            Transaction(6, nov2026, TransactionType.SELL, "NVDA", "엔비디아", 100.0, 130.0, currency = Currency.USD, exchangeRate = 1400.0),
            // 2026 US loss: Buy 10 TSLA @ $250 (rate 1400), Sell 10 @ $200 => -700,000
            Transaction(7, oct2026, TransactionType.BUY, "TSLA", "테슬라", 10.0, 250.0, currency = Currency.USD, exchangeRate = 1400.0),
            Transaction(8, dec2026, TransactionType.SELL, "TSLA", "테슬라", 10.0, 200.0, currency = Currency.USD, exchangeRate = 1400.0)
        )

        // Net 2026 US gain = 4,200,000 - 700,000 = 3,500,000
        // Taxable = 3,500,000 - 2,500,000 = 1,000,000
        // Estimated tax = 1,000,000 * 0.22 = 220,000
        val res = InvestmentCalculatorEngine.calculateUsCapitalGainsTax(
            transactions = txs,
            globalExchangeRate = 1350.0,
            taxYear = 2026,
            nowMillis = dec2026 + 1000L
        )
        assertEquals(2, res.totalSellCount)
        assertEquals(4_200_000.0, res.grossProfitKrw, 1.0)
        assertEquals(-700_000.0, res.grossLossKrw, 1.0)
        assertEquals(3_500_000.0, res.recordedNetGainKrw, 1.0)
        assertEquals(1_000_000.0, res.taxableIncomeKrw, 1.0)
        assertEquals(220_000.0, res.estimatedTaxKrw, 1.0)
        assertEquals(1_000_000.0, res.taxLossHarvestNeededKrw, 1.0)
        assertEquals(0.0, res.remainingTaxFreeAllowanceKrw, 1.0)
    }

    @Test
    fun snowballCompoundsHigherWithDividendReinvestment() {
        val withDrip = InvestmentCalculatorEngine.calculateSnowball(
            initialCapitalKrw = 10_000_000.0,
            monthlyContributionKrw = 1_000_000.0,
            annualGrowthRatePercent = 6.0,
            annualDividendYieldPercent = 4.0,
            reinvestDividends = true
        )
        val noDrip = InvestmentCalculatorEngine.calculateSnowball(
            initialCapitalKrw = 10_000_000.0,
            monthlyContributionKrw = 1_000_000.0,
            annualGrowthRatePercent = 6.0,
            annualDividendYieldPercent = 4.0,
            reinvestDividends = false
        )
        assertEquals(20, withDrip.points.size)
        assertEquals(10_000_000.0 + 1_000_000.0 * 60, withDrip.year5.totalPrincipalKrw, 1.0)
        assertTrue(withDrip.year20.totalAssetKrw > noDrip.year20.totalAssetKrw)
        assertTrue(withDrip.year20.monthlyDividendNetKrw > withDrip.year5.monthlyDividendNetKrw)
    }
}
