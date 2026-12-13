import { useCallback, useEffect, useState } from 'react';
import { useSearchParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { Plus, Pencil, Trash2, PiggyBank, X } from 'lucide-react';
import { budgetApi } from '../api/budgetApi';
import { categoryApi } from '../api/categoryApi';
import { extractErrorMessage } from '../api/axiosClient';
import { useToast } from '../context/ToastContext';
import { ConfirmDialog } from '../components/ConfirmDialog';
import { SkeletonCard } from '../components/Skeleton';
import { formatCurrency, getMonthName, MONTH_OPTIONS } from '../utils/format';
import type { Budget, BudgetPayload, Category } from '../types';

export function BudgetsPage() {
  const { showToast } = useToast();
  const [searchParams, setSearchParams] = useSearchParams();
  const now = new Date();

  const [selectedMonth, setSelectedMonth] = useState<number>(now.getMonth() + 1);
  const [selectedYear, setSelectedYear] = useState<number>(now.getFullYear());
  const [budgets, setBudgets] = useState<Budget[]>([]);
  const [expenseCategories, setExpenseCategories] = useState<Category[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  // Modal state
  const [modalOpen, setModalOpen] = useState(searchParams.get('new') === 'true');
  const [editingBudget, setEditingBudget] = useState<Budget | null>(null);
  const [formError, setFormError] = useState('');

  // Delete state
  const [deleteTarget, setDeleteTarget] = useState<Budget | null>(null);
  const [isDeleting, setIsDeleting] = useState(false);

  const {
    register,
    reset,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<BudgetPayload>();

  const loadData = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const [budgetList, categories] = await Promise.all([
        budgetApi.list(selectedMonth, selectedYear),
        categoryApi.list('EXPENSE'),
      ]);
      setBudgets(budgetList);
      setExpenseCategories(categories);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load budgets'));
    } finally {
      setLoading(false);
    }
  }, [selectedMonth, selectedYear]);

  useEffect(() => {
    loadData();
  }, [loadData]);

  const openCreateModal = useCallback(() => {
    setEditingBudget(null);
    setFormError('');
    reset({
      categoryId: expenseCategories[0]?.id,
      amount: undefined,
      month: selectedMonth,
      year: selectedYear,
    });
    setModalOpen(true);
  }, [expenseCategories, reset, selectedMonth, selectedYear]);

  useEffect(() => {
    if (searchParams.get('new') === 'true' && expenseCategories.length > 0) {
      openCreateModal();
      setSearchParams({}, { replace: true });
    }
  }, [searchParams, expenseCategories.length, openCreateModal, setSearchParams]);

  const openEditModal = (budget: Budget) => {
    setEditingBudget(budget);
    setFormError('');
    reset({
      categoryId: budget.categoryId,
      amount: budget.amount,
      month: budget.month,
      year: budget.year,
    });
    setModalOpen(true);
  };

  const onSubmit = async (data: BudgetPayload) => {
    setFormError('');
    const payload: BudgetPayload = {
      categoryId: Number(data.categoryId),
      amount: Number(data.amount),
      month: Number(data.month),
      year: Number(data.year),
    };

    try {
      if (editingBudget) {
        await budgetApi.update(editingBudget.id, payload);
        showToast('Budget updated', 'success');
      } else {
        await budgetApi.create(payload);
        showToast('Budget created', 'success');
      }
      setModalOpen(false);
      loadData();
    } catch (err) {
      setFormError(extractErrorMessage(err, 'Failed to save budget'));
    }
  };

  const handleConfirmDelete = async () => {
    if (!deleteTarget) return;
    setIsDeleting(true);
    try {
      await budgetApi.remove(deleteTarget.id);
      showToast('Budget deleted', 'success');
      setDeleteTarget(null);
      loadData();
    } catch (err) {
      showToast(extractErrorMessage(err, 'Failed to delete budget'), 'error');
    } finally {
      setIsDeleting(false);
    }
  };

  const yearOptions = [now.getFullYear() - 1, now.getFullYear(), now.getFullYear() + 1];

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Monthly Budgets</h1>
          <p className="text-sm text-slate-500">
            Track spending limits for {getMonthName(selectedMonth)} {selectedYear}.
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <select
            aria-label="Select month"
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
            aria-label="Select year"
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

          <button type="button" onClick={openCreateModal} className="btn-primary">
            <Plus className="h-4 w-4" />
            Create Budget
          </button>
        </div>
      </div>

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm font-medium text-rose-700">
          {error}
        </div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 gap-4 md:grid-cols-2 lg:grid-cols-3">
          <SkeletonCard />
          <SkeletonCard />
          <SkeletonCard />
        </div>
      ) : budgets.length === 0 ? (
        <div className="card py-14 text-center px-4">
          <PiggyBank className="mx-auto h-10 w-10 text-slate-300" />
          <h2 className="mt-3 text-base font-semibold text-slate-900">
            No budgets for {getMonthName(selectedMonth)} {selectedYear}
          </h2>
          <p className="mt-1 text-sm text-slate-500">
            Set spending limits per expense category to monitor utilization and avoid overspending.
          </p>
          <button type="button" onClick={openCreateModal} className="btn-primary mt-4">
            <Plus className="h-4 w-4" />
            Create First Budget
          </button>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-3">
          {budgets.map((budget) => {
            const barColor =
              budget.status === 'SAFE'
                ? 'bg-emerald-500'
                : budget.status === 'WARNING'
                ? 'bg-amber-500'
                : 'bg-rose-500';
            const badgeStyle =
              budget.status === 'SAFE'
                ? 'bg-emerald-50 text-emerald-700 border-emerald-200'
                : budget.status === 'WARNING'
                ? 'bg-amber-50 text-amber-700 border-amber-200'
                : 'bg-rose-50 text-rose-700 border-rose-200';

            return (
              <div key={budget.id} className="card p-5 space-y-4">
                <div className="flex items-start justify-between gap-3">
                  <div>
                    <h3 className="text-base font-semibold text-slate-900">{budget.categoryName}</h3>
                    <p className="text-xs text-slate-500">
                      {getMonthName(budget.month)} {budget.year}
                    </p>
                  </div>
                  <div className="flex items-center gap-1">
                    <span
                      className={`rounded-full border px-2.5 py-0.5 text-[11px] font-semibold ${badgeStyle}`}
                    >
                      {budget.status}
                    </span>
                    <button
                      type="button"
                      onClick={() => openEditModal(budget)}
                      className="rounded-lg p-1.5 text-slate-400 hover:bg-slate-100 hover:text-indigo-600"
                      aria-label="Edit budget"
                    >
                      <Pencil className="h-4 w-4" />
                    </button>
                    <button
                      type="button"
                      onClick={() => setDeleteTarget(budget)}
                      className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                      aria-label="Delete budget"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>

                <div>
                  <div className="flex items-center justify-between text-xs font-medium text-slate-600 mb-1.5">
                    <span>Utilization</span>
                    <span className="font-semibold text-slate-900">
                      {budget.utilizationPercentage}%
                    </span>
                  </div>
                  <div className="h-2.5 w-full overflow-hidden rounded-full bg-slate-100">
                    <div
                      className={`h-full rounded-full transition-all ${barColor}`}
                      style={{ width: `${Math.min(budget.utilizationPercentage, 100)}%` }}
                    />
                  </div>
                </div>

                <div className="grid grid-cols-3 gap-2 border-t border-slate-100 pt-3 text-xs">
                  <div>
                    <p className="text-slate-400">Budget</p>
                    <p className="mt-0.5 font-semibold text-slate-900">
                      {formatCurrency(budget.amount)}
                    </p>
                  </div>
                  <div>
                    <p className="text-slate-400">Spent</p>
                    <p className="mt-0.5 font-semibold text-slate-900">
                      {formatCurrency(budget.spentAmount)}
                    </p>
                  </div>
                  <div>
                    <p className="text-slate-400">Remaining</p>
                    <p
                      className={`mt-0.5 font-semibold ${
                        budget.remainingAmount >= 0 ? 'text-emerald-600' : 'text-rose-600'
                      }`}
                    >
                      {formatCurrency(budget.remainingAmount)}
                    </p>
                  </div>
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Create / Edit Modal */}
      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-sm">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl border border-slate-200">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-lg font-bold text-slate-900">
                {editingBudget ? 'Edit Budget' : 'Create Budget'}
              </h2>
              <button
                type="button"
                onClick={() => setModalOpen(false)}
                className="rounded-lg p-1 text-slate-400 hover:bg-slate-100"
                aria-label="Close modal"
              >
                <X className="h-5 w-5" />
              </button>
            </div>

            {formError && (
              <div className="mb-4 rounded-xl border border-rose-200 bg-rose-50 px-3.5 py-2.5 text-sm text-rose-700">
                {formError}
              </div>
            )}

            <form onSubmit={handleSubmit(onSubmit)} className="space-y-4" noValidate>
              <div>
                <label htmlFor="budget-category" className="block text-sm font-medium text-slate-700 mb-1">
                  Expense Category
                </label>
                <select
                  id="budget-category"
                  className="input-field"
                  {...register('categoryId', { required: 'Category is required', valueAsNumber: true })}
                >
                  {expenseCategories.map((cat) => (
                    <option key={cat.id} value={cat.id}>
                      {cat.name}
                    </option>
                  ))}
                </select>
                {errors.categoryId && (
                  <p className="mt-1 text-xs text-rose-600">{errors.categoryId.message}</p>
                )}
              </div>

              <div>
                <label htmlFor="budget-amount" className="block text-sm font-medium text-slate-700 mb-1">
                  Budget Limit (₹)
                </label>
                <input
                  id="budget-amount"
                  type="number"
                  step="0.01"
                  min="0.01"
                  placeholder="5000"
                  className="input-field"
                  {...register('amount', {
                    required: 'Amount is required',
                    valueAsNumber: true,
                    validate: (v) => (v > 0 ? true : 'Amount must be greater than 0'),
                  })}
                />
                {errors.amount && (
                  <p className="mt-1 text-xs text-rose-600">{errors.amount.message}</p>
                )}
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label htmlFor="budget-month" className="block text-sm font-medium text-slate-700 mb-1">
                    Month
                  </label>
                  <select
                    id="budget-month"
                    className="input-field"
                    {...register('month', { required: true, valueAsNumber: true })}
                  >
                    {MONTH_OPTIONS.map((m) => (
                      <option key={m.value} value={m.value}>
                        {m.label}
                      </option>
                    ))}
                  </select>
                </div>

                <div>
                  <label htmlFor="budget-year" className="block text-sm font-medium text-slate-700 mb-1">
                    Year
                  </label>
                  <input
                    id="budget-year"
                    type="number"
                    min={2000}
                    max={2100}
                    className="input-field"
                    {...register('year', {
                      required: 'Year is required',
                      valueAsNumber: true,
                      min: { value: 2000, message: 'Year >= 2000' },
                      max: { value: 2100, message: 'Year <= 2100' },
                    })}
                  />
                </div>
              </div>

              <div className="flex justify-end gap-3 pt-2">
                <button type="button" onClick={() => setModalOpen(false)} className="btn-secondary">
                  Cancel
                </button>
                <button type="submit" disabled={isSubmitting} className="btn-primary">
                  {isSubmitting ? 'Saving...' : editingBudget ? 'Update Budget' : 'Create Budget'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        isOpen={Boolean(deleteTarget)}
        title="Delete Budget"
        message={`Are you sure you want to delete the ${deleteTarget?.categoryName} budget for ${
          deleteTarget ? getMonthName(deleteTarget.month) : ''
        } ${deleteTarget?.year ?? ''}?`}
        isSubmitting={isDeleting}
        onConfirm={handleConfirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
