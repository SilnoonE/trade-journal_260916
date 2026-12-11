package com.thirteenthapp_stockmemo.util

import com.thirteenthapp_stockmemo.data.model.Currency
import com.thirteenthapp_stockmemo.data.model.Transaction
import com.thirteenthapp_stockmemo.data.model.TransactionType
import java.util.Calendar
import kotlin.math.abs

data class AveragePriceResult(
    val currentTotalCost: Double,
    val additionalTotalCost: Double,
    val newTotalQuantity: Double,
    val newTotalCost: Double,
    val newAvgPrice: Double,
    val avgPriceDiff: Double,
    val avgPriceChangePercent: Double,
    val breakevenRisePercent: Double,
    val isAveragingDown: Boolean
)

data class ExitScenario(
    val targetPrice: Double,
    val grossProceeds: Double,
    val feeAmount: Double,
    val taxAmount: Double,
    val totalCosts: Double,
    val netProfit: Double,
    val netReturnPercent: Double
)

data class TargetStopLossResult(
    val entryCost: Double,
    val targetScenario: ExitScenario,
    val stopLossScenario: ExitScenario,
    val riskRewardRatio: Double
)

data class UsStockTaxItem(
    val name: String,
    val ticker: String,
    val sellCount: Int,
    val realizedGainKrw: Double,
    val deductibleExpensesKrw: Double,
    val netGainKrw: Double
)

data class UsCapitalGainsTaxResult(
    val taxYear: Int,
    val availableYears: List<Int>,
    val totalSellCount: Int,
    val grossProfitKrw: Double,
    val grossLossKrw: Double,
    val recordedNetGainKrw: Double,
    val extraAdjustmentKrw: Double,
    val combinedNetGainKrw: Double,
    val basicDeductionKrw: Double,
    val taxableIncomeKrw: Double,
    val estimatedTaxKrw: Double,
    val taxLossHarvestNeededKrw: Double,
    val remainingTaxFreeAllowanceKrw: Double,
    val stockItems: List<UsStockTaxItem>
)

data class SnowballYearPoint(
    val year: Int,
    val totalPrincipalKrw: Double,
    val totalAssetKrw: Double,
    val totalGainKrw: Double,
    val annualDividendGrossKrw: Double,
    val monthlyDividendGrossKrw: Double,
    val monthlyDividendNetKrw: Double
)

data class SnowballResult(
    val points: List<SnowballYearPoint>,
    val year5: SnowballYearPoint,
    val year10: SnowballYearPoint,
    val year20: SnowballYearPoint
)

object InvestmentCalculatorEngine {

    const val US_BASIC_DEDUCTION_KRW = 2_500_000.0
    const val US_CAPITAL_GAINS_TAX_RATE = 0.22 // 20% capital gains + 2% local income tax
    const val DIVIDEND_TAX_RATE = 0.154        // 15.4% dividend withholding tax

    /**
     * 1. 물타기 · 불타기 평단가 계산기
     */
    fun calculateAveragePrice(
        currentQty: Double,
        currentAvgPrice: Double,
        addQty: Double,
        addPrice: Double
    ): AveragePriceResult? {
        if (currentQty <= 0.0 || currentAvgPrice <= 0.0 || addQty <= 0.0 || addPrice <= 0.0) {
            return null
        }
        val currentTotalCost = currentQty * currentAvgPrice
        val additionalTotalCost = addQty * addPrice
        val newTotalQuantity = currentQty + addQty
        val newTotalCost = currentTotalCost + additionalTotalCost
        val newAvgPrice = newTotalCost / newTotalQuantity
        val avgPriceDiff = newAvgPrice - currentAvgPrice
        val avgPriceChangePercent = (avgPriceDiff / currentAvgPrice) * 100.0
        // Rise needed from additional purchase price (assumed current market price) to reach new avg price
        val breakevenRisePercent = ((newAvgPrice - addPrice) / addPrice) * 100.0

        return AveragePriceResult(
            currentTotalCost = currentTotalCost,
            additionalTotalCost = additionalTotalCost,
            newTotalQuantity = newTotalQuantity,
            newTotalCost = newTotalCost,
            newAvgPrice = newAvgPrice,
            avgPriceDiff = avgPriceDiff,
            avgPriceChangePercent = avgPriceChangePercent,
            breakevenRisePercent = breakevenRisePercent,
            isAveragingDown = addPrice < currentAvgPrice
        )
    }

    /**
     * 2. 목표가 · 손절가 시뮬레이터 (수수료·세금 차감 후 실제 순손익 & 손익비)
     */
    fun calculateTargetStopLoss(
        quantity: Double,
        avgPrice: Double,
        targetGainPercent: Double,
        stopLossPercent: Double,
        feeRatePercent: Double,
        sellTaxRatePercent: Double
    ): TargetStopLossResult? {
        if (quantity <= 0.0 || avgPrice <= 0.0) return null
        val safeTargetPct = targetGainPercent.coerceAtLeast(0.0)
        val safeStopPct = abs(stopLossPercent).coerceIn(0.0, 99.9)
        val safeFeeRate = feeRatePercent.coerceAtLeast(0.0) / 100.0
        val safeTaxRate = sellTaxRatePercent.coerceAtLeast(0.0) / 100.0

        val entryCost = quantity * avgPrice
        val buyFee = entryCost * safeFeeRate

        fun buildScenario(priceMultiplier: Double): ExitScenario {
            val exitPrice = avgPrice * priceMultiplier
            val grossProceeds = quantity * exitPrice
            val sellFee = grossProceeds * safeFeeRate
            val feeAmount = buyFee + sellFee
            val taxAmount = grossProceeds * safeTaxRate
            val totalCosts = feeAmount + taxAmount
            val netProfit = (grossProceeds - entryCost) - totalCosts
            val netReturnPercent = (netProfit / entryCost) * 100.0
            return ExitScenario(
                targetPrice = exitPrice,
                grossProceeds = grossProceeds,
                feeAmount = feeAmount,
                taxAmount = taxAmount,
                totalCosts = totalCosts,
                netProfit = netProfit,
                netReturnPercent = netReturnPercent
            )
        }

        val targetScenario = buildScenario(1.0 + safeTargetPct / 100.0)
        val stopScenario = buildScenario(1.0 - safeStopPct / 100.0)
        val riskAbs = abs(stopScenario.netProfit)
        val riskRewardRatio = if (riskAbs > 1e-6 && targetScenario.netProfit > 0.0) {
            targetScenario.netProfit / riskAbs
        } else {
            0.0
        }

        return TargetStopLossResult(
            entryCost = entryCost,
            targetScenario = targetScenario,
            stopLossScenario = stopScenario,
            riskRewardRatio = riskRewardRatio
        )
    }

    /**
     * 3. 미국주식 양도소득세 계산기 (앱 내 올해 USD 실현손익 자동 합산 + 250만 원 공제 + 22% 세율 + 절세 가이드)
     */
    fun calculateUsCapitalGainsTax(
        transactions: List<Transaction>,
        globalExchangeRate: Double,
        taxYear: Int = Calendar.getInstance().get(Calendar.YEAR),
        extraAdjustmentKrw: Double = 0.0,
        nowMillis: Long = System.currentTimeMillis()
    ): UsCapitalGainsTaxResult {
        val endOfToday = Formatters.endOfTodayMillis(nowMillis)
        val currentYear = Calendar.getInstance().apply { timeInMillis = nowMillis }.get(Calendar.YEAR)

        val usdTrades = transactions
            .filter { it.currency == Currency.USD && it.date <= endOfToday }
            .sortedWith(compareBy<Transaction> { it.date }.thenBy { it.id })

        val yearsFound = mutableSetOf(currentYear, taxYear)
        val cal = Calendar.getInstance()

        data class UsHoldingCost(var qty: Double, var costKrw: Double, var ticker: String)
        data class StockAcc(
            val ticker: String,
            var sellCount: Int = 0,
            var realizedGainKrw: Double = 0.0,
            var expensesKrw: Double = 0.0
        )

        val holdings = mutableMapOf<String, UsHoldingCost>()
        val stockAccumulators = mutableMapOf<String, StockAcc>()
        var totalSellCount = 0

        usdTrades.forEach { tx ->
            val rate = Formatters.effectiveExchangeRate(tx, globalExchangeRate)
            cal.timeInMillis = tx.date
            val txYear = cal.get(Calendar.YEAR)

            when (tx.type) {
                TransactionType.BUY -> {
                    val state = holdings.getOrPut(tx.name) { UsHoldingCost(0.0, 0.0, tx.ticker) }
                    if (tx.ticker.isNotBlank()) state.ticker = tx.ticker
                    // Acquisition cost includes purchase brokerage fees/taxes (necessary expenses)
                    val buyCostKrw = (tx.price * tx.quantity + tx.fee + tx.tax) * rate
                    state.qty += tx.quantity
                    state.costKrw += buyCostKrw
                }
                TransactionType.SELL -> {
                    yearsFound.add(txYear)
                    val state = holdings[tx.name]
                    if (state != null && state.qty > 1e-9) {
                        val avgCostKrw = state.costKrw / state.qty
                        val effectiveSellQty = minOf(tx.quantity, state.qty)
                        val grossGainKrw = (tx.price * rate - avgCostKrw) * effectiveSellQty
                        val sellExpensesKrw = (tx.fee + tx.tax) * rate

                        if (txYear == taxYear) {
                            totalSellCount++
                            val acc = stockAccumulators.getOrPut(tx.name) {
                                StockAcc(ticker = tx.ticker.ifBlank { state.ticker })
                            }
                            acc.sellCount++
                            acc.realizedGainKrw += grossGainKrw
                            acc.expensesKrw += sellExpensesKrw
                        }

                        state.qty -= effectiveSellQty
                        state.costKrw -= avgCostKrw * effectiveSellQty
                        if (state.qty <= 1e-9) {
                            holdings.remove(tx.name)
                        }
                    }
                }
                else -> Unit
            }
        }

        val stockItems = stockAccumulators.map { (name, acc) ->
            UsStockTaxItem(
                name = name,
                ticker = acc.ticker,
                sellCount = acc.sellCount,
                realizedGainKrw = acc.realizedGainKrw,
                deductibleExpensesKrw = acc.expensesKrw,
                netGainKrw = acc.realizedGainKrw - acc.expensesKrw
            )
        }.sortedByDescending { it.netGainKrw }

        var grossProfitKrw = 0.0
        var grossLossKrw = 0.0
        stockItems.forEach { item ->
            if (item.netGainKrw >= 0.0) grossProfitKrw += item.netGainKrw
            else grossLossKrw += item.netGainKrw
        }
        val recordedNetGainKrw = grossProfitKrw + grossLossKrw
        val combinedNetGainKrw = recordedNetGainKrw + extraAdjustmentKrw
        val taxableIncomeKrw = (combinedNetGainKrw - US_BASIC_DEDUCTION_KRW).coerceAtLeast(0.0)
        val estimatedTaxKrw = taxableIncomeKrw * US_CAPITAL_GAINS_TAX_RATE
        val taxLossHarvestNeededKrw = taxableIncomeKrw
        val remainingTaxFreeAllowanceKrw = (US_BASIC_DEDUCTION_KRW - combinedNetGainKrw.coerceAtLeast(0.0)).coerceAtLeast(0.0)

        return UsCapitalGainsTaxResult(
            taxYear = taxYear,
            availableYears = yearsFound.filter { it <= currentYear }.sortedDescending(),
            totalSellCount = totalSellCount,
            grossProfitKrw = grossProfitKrw,
            grossLossKrw = grossLossKrw,
            recordedNetGainKrw = recordedNetGainKrw,
            extraAdjustmentKrw = extraAdjustmentKrw,
            combinedNetGainKrw = combinedNetGainKrw,
            basicDeductionKrw = US_BASIC_DEDUCTION_KRW,
            taxableIncomeKrw = taxableIncomeKrw,
            estimatedTaxKrw = estimatedTaxKrw,
            taxLossHarvestNeededKrw = taxLossHarvestNeededKrw,
            remainingTaxFreeAllowanceKrw = remainingTaxFreeAllowanceKrw,
            stockItems = stockItems
        )
    }

    /**
     * 4. 복리 · 배당 스노우볼 계산기 (월 적립식 20년 시뮬레이션)
     */
    fun calculateSnowball(
        initialCapitalKrw: Double,
        monthlyContributionKrw: Double,
        annualGrowthRatePercent: Double,
        annualDividendYieldPercent: Double,
        reinvestDividends: Boolean = true,
        maxYears: Int = 20
    ): SnowballResult {
        val safeInitial = initialCapitalKrw.coerceAtLeast(0.0)
        val safeMonthly = monthlyContributionKrw.coerceAtLeast(0.0)
        val monthlyGrowthRate = (annualGrowthRatePercent.coerceIn(-50.0, 100.0) / 100.0) / 12.0
        val divYieldRate = annualDividendYieldPercent.coerceIn(0.0, 50.0) / 100.0
        val monthlyDivRate = divYieldRate / 12.0

        var principal = safeInitial
        var asset = safeInitial
        val points = mutableListOf<SnowballYearPoint>()

        for (year in 1..maxYears.coerceAtLeast(20)) {
            for (month in 1..12) {
                principal += safeMonthly
                asset += safeMonthly
                asset *= (1.0 + monthlyGrowthRate)
                if (reinvestDividends && monthlyDivRate > 0.0) {
                    val netMonthlyDiv = asset * monthlyDivRate * (1.0 - DIVIDEND_TAX_RATE)
                    asset += netMonthlyDiv
                }
            }
            val annualDivGross = asset * divYieldRate
            val monthlyDivGross = annualDivGross / 12.0
            val monthlyDivNet = monthlyDivGross * (1.0 - DIVIDEND_TAX_RATE)
            points.add(
                SnowballYearPoint(
                    year = year,
                    totalPrincipalKrw = principal,
                    totalAssetKrw = asset,
                    totalGainKrw = asset - principal,
                    annualDividendGrossKrw = annualDivGross,
                    monthlyDividendGrossKrw = monthlyDivGross,
                    monthlyDividendNetKrw = monthlyDivNet
                )
            )
        }

        return SnowballResult(
            points = points,
            year5 = points[4],
            year10 = points[9],
            year20 = points[19]
        )
    }
}
