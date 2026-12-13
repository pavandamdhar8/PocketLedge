import { useCallback, useEffect, useState } from 'react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  CartesianGrid,
  Tooltip,
  Legend,
  LineChart,
  Line,
} from 'recharts';
import { Award, TrendingUp, TrendingDown, Calculator, PiggyBank } from 'lucide-react';
import { analyticsApi } from '../api/analyticsApi';
import { extractErrorMessage } from '../api/axiosClient';
import { formatCurrency, getMonthName, MONTH_OPTIONS } from '../utils/format';
import { SkeletonCard, SkeletonRows } from '../components/Skeleton';
import type { CategoryExpense, DashboardSummary, MonthlyTrend } from '../types';

export function AnalyticsPage() {
  const now = new Date();
  const [selectedMonth, setSelectedMonth] = useState<number>(now.getMonth() + 1);
  const [selectedYear, setSelectedYear] = useState<number>(now.getFullYear());

  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [categoryExpenses, setCategoryExpenses] = useState<CategoryExpense[]>([]);
  const [monthlyTrend, setMonthlyTrend] = useState<MonthlyTrend[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadAnalytics = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [summaryData, categoryData, trendData] = await Promise.all([
        analyticsApi.getSummary(selectedMonth, selectedYear),
        analyticsApi.getCategoryExpenses(selectedMonth, selectedYear),
        analyticsApi.getMonthlyTrend(undefined, selectedYear),
      ]);
      setSummary(summaryData);
      setCategoryExpenses(categoryData);
      setMonthlyTrend(trendData);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load analytics data'));
    } finally {
      setLoading(false);
    }
  }, [selectedMonth, selectedYear]);

  useEffect(() => {
    loadAnalytics();
  }, [loadAnalytics]);

  const yearOptions = [now.getFullYear() - 2, now.getFullYear() - 1, now.getFullYear(), now.getFullYear() + 1];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Analytics & Insights</h1>
          <p className="text-sm text-slate-500">
            Backend-calculated financial metrics for {getMonthName(selectedMonth)} {selectedYear}
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          <select
            aria-label="Analytics month"
            value={selectedMonth}
            onChange={(e) => setSelectedMonth(Number(e.target.value))}
            className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm font-medium text-slate-700"
          >
            {MONTH_OPTIONS.map((m) => (
              <option key={m.value} value={m.value}>
                {m.label}
              </option>
            ))}
          </select>

          <select
            aria-label="Analytics year"
            value={selectedYear}
            onChange={(e) => setSelectedYear(Number(e.target.value))}
            className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm font-medium text-slate-700"
          >
            {yearOptions.map((y) => (
              <option key={y} value={y}>
                {y}
              </option>
            ))}
          </select>
        </div>
      </div>

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm font-medium text-rose-700">
          {error}
        </div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-5">
          <SkeletonCard />
          <SkeletonCard />
          <SkeletonCard />
          <SkeletonCard />
          <SkeletonCard />
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-5">
          <div className="card p-5">
            <div className="flex items-center justify-between text-slate-500">
              <span className="text-xs font-semibold uppercase">Total Income</span>
              <TrendingUp className="h-4 w-4 text-emerald-600" />
            </div>
            <p className="mt-2.5 text-xl font-bold text-emerald-600">
              {formatCurrency(summary?.totalIncome)}
            </p>
          </div>

          <div className="card p-5">
            <div className="flex items-center justify-between text-slate-500">
              <span className="text-xs font-semibold uppercase">Total Expenses</span>
              <TrendingDown className="h-4 w-4 text-rose-600" />
            </div>
            <p className="mt-2.5 text-xl font-bold text-rose-600">
              {formatCurrency(summary?.totalExpenses)}
            </p>
          </div>

          <div className="card p-5">
            <div className="flex items-center justify-between text-slate-500">
              <span className="text-xs font-semibold uppercase">Net Savings</span>
              <PiggyBank className="h-4 w-4 text-indigo-600" />
            </div>
            <p className="mt-2.5 text-xl font-bold text-slate-900">
              {formatCurrency(summary?.currentBalance)}
            </p>
          </div>

          <div className="card p-5">
            <div className="flex items-center justify-between text-slate-500">
              <span className="text-xs font-semibold uppercase">Avg Monthly Spend</span>
              <Calculator className="h-4 w-4 text-sky-600" />
            </div>
            <p className="mt-2.5 text-xl font-bold text-slate-900">
              {formatCurrency(summary?.averageMonthlySpending)}
            </p>
          </div>

          <div className="card p-5">
            <div className="flex items-center justify-between text-slate-500">
              <span className="text-xs font-semibold uppercase">Top Expense</span>
              <Award className="h-4 w-4 text-amber-500" />
            </div>
            <p className="mt-2.5 text-lg font-bold text-slate-900 truncate">
              {summary?.highestSpendingCategory ?? 'None'}
            </p>
            <p className="text-xs text-slate-500">
              {formatCurrency(summary?.highestSpendingCategoryAmount)}
            </p>
          </div>
        </div>
      )}

      {/* Yearly Monthly Chart */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="card p-5">
          <h2 className="text-base font-semibold text-slate-900">
            Monthly Income & Expense ({selectedYear})
          </h2>
          <p className="text-xs text-slate-500 mb-4">12-month comparison across {selectedYear}</p>
          <div className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <BarChart data={monthlyTrend}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
                <XAxis dataKey="label" tick={{ fontSize: 11, fill: '#64748b' }} />
                <YAxis tick={{ fontSize: 11, fill: '#64748b' }} />
                <Tooltip formatter={(value: number) => formatCurrency(value)} />
                <Legend />
                <Bar dataKey="income" name="Income" fill="#10b981" radius={[4, 4, 0, 0]} />
                <Bar dataKey="expense" name="Expense" fill="#f43f5e" radius={[4, 4, 0, 0]} />
              </BarChart>
            </ResponsiveContainer>
          </div>
        </div>

        <div className="card p-5">
          <h2 className="text-base font-semibold text-slate-900">Monthly Savings Trend ({selectedYear})</h2>
          <p className="text-xs text-slate-500 mb-4">Net savings (Income - Expense) each month</p>
          <div className="h-72">
            <ResponsiveContainer width="100%" height="100%">
              <LineChart data={monthlyTrend}>
                <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
                <XAxis dataKey="label" tick={{ fontSize: 11, fill: '#64748b' }} />
                <YAxis tick={{ fontSize: 11, fill: '#64748b' }} />
                <Tooltip formatter={(value: number) => formatCurrency(value)} />
                <Line
                  type="monotone"
                  dataKey="savings"
                  name="Net Savings"
                  stroke="#4f46e5"
                  strokeWidth={2.5}
                  dot={{ r: 3 }}
                />
              </LineChart>
            </ResponsiveContainer>
          </div>
        </div>
      </div>

      {/* Category-wise Spending Breakdown Table */}
      <div className="card p-5">
        <h2 className="text-base font-semibold text-slate-900">
          Category-wise Spending ({getMonthName(selectedMonth)} {selectedYear})
        </h2>
        <p className="text-xs text-slate-500 mb-4">Share of monthly expenses by category</p>

        {loading ? (
          <SkeletonRows rows={4} />
        ) : categoryExpenses.length === 0 ? (
          <p className="py-8 text-center text-sm text-slate-500">
            No expense data recorded for {getMonthName(selectedMonth)} {selectedYear}.
          </p>
        ) : (
          <div className="space-y-3">
            {categoryExpenses.map((item) => (
              <div key={item.categoryId} className="space-y-1">
                <div className="flex items-center justify-between text-sm">
                  <span className="font-medium text-slate-800">{item.categoryName}</span>
                  <span className="font-semibold text-slate-900">
                    {formatCurrency(item.totalAmount)}{' '}
                    <span className="text-xs font-normal text-slate-500">({item.percentage}%)</span>
                  </span>
                </div>
                <div className="h-2 w-full rounded-full bg-slate-100 overflow-hidden">
                  <div
                    className="h-full rounded-full bg-indigo-600"
                    style={{ width: `${Math.min(item.percentage, 100)}%` }}
                  />
                </div>
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
