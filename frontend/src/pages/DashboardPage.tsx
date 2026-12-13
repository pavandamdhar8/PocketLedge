import { useCallback, useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import {
  TrendingUp,
  TrendingDown,
  Wallet,
  PiggyBank,
  Plus,
  ArrowUpRight,
  ArrowDownRight,
  Receipt,
  RefreshCw,
} from 'lucide-react';
import {
  ResponsiveContainer,
  BarChart,
  Bar,
  XAxis,
  YAxis,
  Tooltip,
  CartesianGrid,
  PieChart,
  Pie,
  Cell,
  AreaChart,
  Area,
  Legend,
} from 'recharts';
import { analyticsApi } from '../api/analyticsApi';
import { transactionApi } from '../api/transactionApi';
import { extractErrorMessage } from '../api/axiosClient';
import { formatCurrency, formatDate, getMonthName, MONTH_OPTIONS } from '../utils/format';
import { SkeletonCard, SkeletonRows } from '../components/Skeleton';
import type {
  Budget,
  CategoryExpense,
  DashboardSummary,
  MonthlyTrend,
  Transaction,
} from '../types';

const CHART_COLORS = ['#4f46e5', '#0ea5e9', '#10b981', '#f59e0b', '#ec4899', '#8b5cf6', '#64748b'];

export function DashboardPage() {
  const now = new Date();
  const [selectedMonth, setSelectedMonth] = useState<number>(now.getMonth() + 1);
  const [selectedYear, setSelectedYear] = useState<number>(now.getFullYear());

  const [summary, setSummary] = useState<DashboardSummary | null>(null);
  const [categoryExpenses, setCategoryExpenses] = useState<CategoryExpense[]>([]);
  const [monthlyTrend, setMonthlyTrend] = useState<MonthlyTrend[]>([]);
  const [budgets, setBudgets] = useState<Budget[]>([]);
  const [recentTransactions, setRecentTransactions] = useState<Transaction[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const loadDashboard = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [summaryData, categoryData, trendData, budgetData, txPage] = await Promise.all([
        analyticsApi.getSummary(selectedMonth, selectedYear),
        analyticsApi.getCategoryExpenses(selectedMonth, selectedYear),
        analyticsApi.getMonthlyTrend(6),
        analyticsApi.getBudgetStatus(selectedMonth, selectedYear),
        transactionApi.list({ page: 0, size: 5, sortBy: 'transactionDate', sortDir: 'desc' }),
      ]);
      setSummary(summaryData);
      setCategoryExpenses(categoryData);
      setMonthlyTrend(trendData);
      setBudgets(budgetData);
      setRecentTransactions(txPage.content);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load dashboard data'));
    } finally {
      setLoading(false);
    }
  }, [selectedMonth, selectedYear]);

  useEffect(() => {
    loadDashboard();
  }, [loadDashboard]);

  const yearOptions = [now.getFullYear() - 2, now.getFullYear() - 1, now.getFullYear(), now.getFullYear() + 1];

  return (
    <div className="space-y-6">
      {/* Header & Quick Actions */}
      <div className="flex flex-col gap-4 lg:flex-row lg:items-center lg:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Financial Dashboard</h1>
          <p className="text-sm text-slate-500">
            Overview for {getMonthName(selectedMonth)} {selectedYear}
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <select
            aria-label="Filter month"
            value={selectedMonth}
            onChange={(e) => setSelectedMonth(Number(e.target.value))}
            className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm font-medium text-slate-700 focus:border-indigo-500 focus:outline-none"
          >
            {MONTH_OPTIONS.map((m) => (
              <option key={m.value} value={m.value}>
                {m.label}
              </option>
            ))}
          </select>

          <select
            aria-label="Filter year"
            value={selectedYear}
            onChange={(e) => setSelectedYear(Number(e.target.value))}
            className="rounded-xl border border-slate-200 bg-white px-3 py-2 text-sm font-medium text-slate-700 focus:border-indigo-500 focus:outline-none"
          >
            {yearOptions.map((y) => (
              <option key={y} value={y}>
                {y}
              </option>
            ))}
          </select>

          <Link to="/transactions/new?type=INCOME" className="btn-secondary">
            <Plus className="h-4 w-4 text-emerald-600" />
            Add Income
          </Link>
          <Link to="/transactions/new?type=EXPENSE" className="btn-primary">
            <Plus className="h-4 w-4" />
            Add Expense
          </Link>
          <Link to="/budgets?new=true" className="btn-secondary">
            <PiggyBank className="h-4 w-4 text-indigo-600" />
            Create Budget
          </Link>
        </div>
      </div>

      {error && (
        <div className="card border-rose-200 bg-rose-50 p-4 flex items-center justify-between gap-4">
          <p className="text-sm font-medium text-rose-700">{error}</p>
          <button type="button" onClick={loadDashboard} className="btn-secondary py-1.5 text-xs">
            <RefreshCw className="h-3.5 w-3.5" />
            Retry
          </button>
        </div>
      )}

      {/* KPI Cards */}
      {loading ? (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <SkeletonCard />
          <SkeletonCard />
          <SkeletonCard />
          <SkeletonCard />
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 xl:grid-cols-4">
          <div className="card p-5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Total Balance
              </span>
              <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-indigo-50 text-indigo-600">
                <Wallet className="h-4 w-4" />
              </div>
            </div>
            <p className="mt-3 text-2xl font-bold text-slate-900">
              {formatCurrency(summary?.currentBalance)}
            </p>
            <p className="mt-1.5 text-xs text-slate-500">
              All-time: {formatCurrency(summary?.totalIncome)} in · {formatCurrency(summary?.totalExpenses)} out
            </p>
          </div>

          <div className="card p-5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Monthly Income
              </span>
              <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-emerald-50 text-emerald-600">
                <TrendingUp className="h-4 w-4" />
              </div>
            </div>
            <p className="mt-3 text-2xl font-bold text-emerald-600">
              {formatCurrency(summary?.monthlyIncome)}
            </p>
            <p className="mt-1.5 text-xs text-slate-500">
              Total transactions recorded: {summary?.transactionCount ?? 0}
            </p>
          </div>

          <div className="card p-5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Monthly Expenses
              </span>
              <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-rose-50 text-rose-600">
                <TrendingDown className="h-4 w-4" />
              </div>
            </div>
            <p className="mt-3 text-2xl font-bold text-rose-600">
              {formatCurrency(summary?.monthlyExpenses)}
            </p>
            <p className="mt-1.5 text-xs text-slate-500">
              Budget used: {summary?.budgetUtilizationPercentage ?? 0}%
            </p>
          </div>

          <div className="card p-5">
            <div className="flex items-center justify-between">
              <span className="text-xs font-semibold uppercase tracking-wider text-slate-500">
                Monthly Savings
              </span>
              <div className="flex h-9 w-9 items-center justify-center rounded-xl bg-sky-50 text-sky-600">
                <PiggyBank className="h-4 w-4" />
              </div>
            </div>
            <p
              className={`mt-3 text-2xl font-bold ${
                (summary?.monthlySavings ?? 0) >= 0 ? 'text-slate-900' : 'text-rose-600'
              }`}
            >
              {formatCurrency(summary?.monthlySavings)}
            </p>
            <p className="mt-1.5 text-xs text-slate-500">
              Top category: {summary?.highestSpendingCategory ?? 'None'}
            </p>
          </div>
        </div>
      )}

      {/* Charts Row 1 */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-3">
        <div className="card p-5 lg:col-span-2">
          <div className="flex items-center justify-between mb-4">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Income vs Expense</h2>
              <p className="text-xs text-slate-500">Last 6 months comparison</p>
            </div>
          </div>
          {loading ? (
            <div className="h-72 animate-pulse rounded-xl bg-slate-100" />
          ) : (
            <div className="h-72">
              <ResponsiveContainer width="100%" height="100%">
                <BarChart data={monthlyTrend} margin={{ top: 10, right: 10, left: 0, bottom: 0 }}>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
                  <XAxis dataKey="label" tick={{ fontSize: 12, fill: '#64748b' }} />
                  <YAxis tick={{ fontSize: 12, fill: '#64748b' }} />
                  <Tooltip formatter={(value: number) => formatCurrency(value)} />
                  <Legend />
                  <Bar dataKey="income" name="Income" fill="#10b981" radius={[6, 6, 0, 0]} />
                  <Bar dataKey="expense" name="Expense" fill="#f43f5e" radius={[6, 6, 0, 0]} />
                </BarChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>

        <div className="card p-5">
          <div className="mb-4">
            <h2 className="text-base font-semibold text-slate-900">Expense by Category</h2>
            <p className="text-xs text-slate-500">
              {getMonthName(selectedMonth)} {selectedYear} breakdown
            </p>
          </div>
          {loading ? (
            <div className="h-72 animate-pulse rounded-xl bg-slate-100" />
          ) : categoryExpenses.length === 0 ? (
            <div className="h-72 flex flex-col items-center justify-center text-center text-sm text-slate-500">
              <p>No expenses recorded for this month yet.</p>
              <Link to="/transactions/new?type=EXPENSE" className="mt-2 text-indigo-600 font-medium">
                Add your first expense
              </Link>
            </div>
          ) : (
            <div className="h-72">
              <ResponsiveContainer width="100%" height="100%">
                <PieChart>
                  <Pie
                    data={categoryExpenses}
                    dataKey="totalAmount"
                    nameKey="categoryName"
                    cx="50%"
                    cy="46%"
                    innerRadius={52}
                    outerRadius={82}
                    paddingAngle={3}
                  >
                    {categoryExpenses.map((entry, idx) => (
                      <Cell key={entry.categoryId} fill={CHART_COLORS[idx % CHART_COLORS.length]} />
                    ))}
                  </Pie>
                  <Tooltip formatter={(value: number) => formatCurrency(value)} />
                  <Legend />
                </PieChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>
      </div>

      {/* Charts Row 2: Monthly Spending Trend & Budget Progress */}
      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        <div className="card p-5">
          <div className="mb-4">
            <h2 className="text-base font-semibold text-slate-900">Monthly Spending Trend</h2>
            <p className="text-xs text-slate-500">Expense trajectory over the past 6 months</p>
          </div>
          {loading ? (
            <div className="h-64 animate-pulse rounded-xl bg-slate-100" />
          ) : (
            <div className="h-64">
              <ResponsiveContainer width="100%" height="100%">
                <AreaChart data={monthlyTrend} margin={{ top: 10, right: 10, left: 0, bottom: 0 }}>
                  <defs>
                    <linearGradient id="expenseGrad" x1="0" y1="0" x2="0" y2="1">
                      <stop offset="5%" stopColor="#6366f1" stopOpacity={0.3} />
                      <stop offset="95%" stopColor="#6366f1" stopOpacity={0} />
                    </linearGradient>
                  </defs>
                  <CartesianGrid strokeDasharray="3 3" stroke="#e2e8f0" vertical={false} />
                  <XAxis dataKey="label" tick={{ fontSize: 12, fill: '#64748b' }} />
                  <YAxis tick={{ fontSize: 12, fill: '#64748b' }} />
                  <Tooltip formatter={(value: number) => formatCurrency(value)} />
                  <Area
                    type="monotone"
                    dataKey="expense"
                    name="Spending"
                    stroke="#4f46e5"
                    strokeWidth={2.5}
                    fillOpacity={1}
                    fill="url(#expenseGrad)"
                  />
                </AreaChart>
              </ResponsiveContainer>
            </div>
          )}
        </div>

        <div className="card p-5">
          <div className="flex items-center justify-between mb-4">
            <div>
              <h2 className="text-base font-semibold text-slate-900">Budget Utilization</h2>
              <p className="text-xs text-slate-500">
                {getMonthName(selectedMonth)} {selectedYear} limits
              </p>
            </div>
            <Link to="/budgets" className="text-xs font-semibold text-indigo-600 hover:text-indigo-700">
              Manage budgets →
            </Link>
          </div>

          {loading ? (
            <SkeletonRows rows={4} />
          ) : budgets.length === 0 ? (
            <div className="h-56 flex flex-col items-center justify-center text-center text-sm text-slate-500">
              <p>No monthly budgets configured for {getMonthName(selectedMonth)}.</p>
              <Link to="/budgets?new=true" className="mt-2 font-semibold text-indigo-600">
                Create a budget
              </Link>
            </div>
          ) : (
            <div className="space-y-4">
              {budgets.slice(0, 5).map((b) => {
                const barColor =
                  b.status === 'SAFE'
                    ? 'bg-emerald-500'
                    : b.status === 'WARNING'
                    ? 'bg-amber-500'
                    : 'bg-rose-500';
                const badgeColor =
                  b.status === 'SAFE'
                    ? 'bg-emerald-50 text-emerald-700'
                    : b.status === 'WARNING'
                    ? 'bg-amber-50 text-amber-700'
                    : 'bg-rose-50 text-rose-700';

                return (
                  <div key={b.id} className="space-y-1.5">
                    <div className="flex items-center justify-between text-sm">
                      <div className="flex items-center gap-2">
                        <span className="font-medium text-slate-800">{b.categoryName}</span>
                        <span className={`rounded-full px-2 py-0.5 text-[11px] font-semibold ${badgeColor}`}>
                          {b.status}
                        </span>
                      </div>
                      <span className="text-xs font-medium text-slate-600">
                        {formatCurrency(b.spentAmount)} / {formatCurrency(b.amount)} ({b.utilizationPercentage}%)
                      </span>
                    </div>
                    <div className="h-2 w-full overflow-hidden rounded-full bg-slate-100">
                      <div
                        className={`h-full rounded-full transition-all ${barColor}`}
                        style={{ width: `${Math.min(b.utilizationPercentage, 100)}%` }}
                      />
                    </div>
                  </div>
                );
              })}
            </div>
          )}
        </div>
      </div>

      {/* Recent Transactions */}
      <div className="card p-5">
        <div className="flex items-center justify-between mb-4">
          <div>
            <h2 className="text-base font-semibold text-slate-900">Recent Transactions</h2>
            <p className="text-xs text-slate-500">Latest activity across your accounts</p>
          </div>
          <Link to="/transactions" className="text-xs font-semibold text-indigo-600 hover:text-indigo-700">
            View all →
          </Link>
        </div>

        {loading ? (
          <SkeletonRows rows={4} />
        ) : recentTransactions.length === 0 ? (
          <div className="py-10 text-center">
            <Receipt className="mx-auto h-9 w-9 text-slate-300" />
            <p className="mt-2 text-sm font-medium text-slate-600">No transactions yet</p>
            <p className="text-xs text-slate-400">Record your first income or expense to get started.</p>
          </div>
        ) : (
          <div className="divide-y divide-slate-100">
            {recentTransactions.map((tx) => {
              const isIncome = tx.type === 'INCOME';
              return (
                <div key={tx.id} className="flex items-center justify-between py-3.5 gap-4">
                  <div className="flex items-center gap-3 min-w-0">
                    <div
                      className={`flex h-9 w-9 shrink-0 items-center justify-center rounded-xl ${
                        isIncome ? 'bg-emerald-50 text-emerald-600' : 'bg-rose-50 text-rose-600'
                      }`}
                    >
                      {isIncome ? (
                        <ArrowUpRight className="h-4 w-4" />
                      ) : (
                        <ArrowDownRight className="h-4 w-4" />
                      )}
                    </div>
                    <div className="min-w-0">
                      <p className="truncate text-sm font-semibold text-slate-900">
                        {tx.description || tx.categoryName}
                      </p>
                      <p className="text-xs text-slate-500">
                        {tx.categoryName} · {formatDate(tx.transactionDate)}
                      </p>
                    </div>
                  </div>
                  <span
                    className={`text-sm font-semibold shrink-0 ${
                      isIncome ? 'text-emerald-600' : 'text-rose-600'
                    }`}
                  >
                    {isIncome ? '+' : '-'}
                    {formatCurrency(tx.amount)}
                  </span>
                </div>
              );
            })}
          </div>
        )}
      </div>
    </div>
  );
}
