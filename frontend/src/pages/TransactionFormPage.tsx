import { useEffect, useState } from 'react';
import { Link, useNavigate, useParams, useSearchParams } from 'react-router-dom';
import { useForm } from 'react-hook-form';
import { ArrowLeft, Save } from 'lucide-react';
import { categoryApi } from '../api/categoryApi';
import { transactionApi } from '../api/transactionApi';
import { extractErrorMessage } from '../api/axiosClient';
import { useToast } from '../context/ToastContext';
import { todayIsoDate } from '../utils/format';
import type { Category, TransactionPayload, TransactionType } from '../types';

export function TransactionFormPage() {
  const { id } = useParams();
  const isEditing = Boolean(id);
  const [searchParams] = useSearchParams();
  const initialTypeParam = searchParams.get('type');
  const defaultType: TransactionType =
    initialTypeParam === 'INCOME' ? 'INCOME' : 'EXPENSE';

  const navigate = useNavigate();
  const { showToast } = useToast();

  const [categories, setCategories] = useState<Category[]>([]);
  const [loadingInitial, setLoadingInitial] = useState(true);
  const [serverError, setServerError] = useState('');

  const {
    register,
    watch,
    setValue,
    reset,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<TransactionPayload>({
    defaultValues: {
      type: defaultType,
      amount: undefined,
      categoryId: undefined,
      description: '',
      transactionDate: todayIsoDate(),
    },
  });

  const selectedType = watch('type');

  useEffect(() => {
    let active = true;

    async function loadInitial() {
      setLoadingInitial(true);
      try {
        const allCategories = await categoryApi.list();
        if (!active) return;
        setCategories(allCategories);

        if (isEditing && id) {
          const tx = await transactionApi.getById(Number(id));
          if (!active) return;
          reset({
            type: tx.type,
            amount: tx.amount,
            categoryId: tx.categoryId,
            description: tx.description || '',
            transactionDate: tx.transactionDate,
          });
        }
      } catch (err) {
        if (active) {
          setServerError(extractErrorMessage(err, 'Unable to load transaction form'));
        }
      } finally {
        if (active) setLoadingInitial(false);
      }
    }

    loadInitial();
    return () => {
      active = false;
    };
  }, [id, isEditing, reset]);

  const filteredCategories = categories.filter((c) => c.type === selectedType);

  // Ensure selected category always matches selected transaction type
  useEffect(() => {
    if (loadingInitial || filteredCategories.length === 0) return;
    const currentCatId = watch('categoryId');
    const stillValid = filteredCategories.some((c) => c.id === Number(currentCatId));
    if (!stillValid) {
      setValue('categoryId', filteredCategories[0].id);
    }
  }, [selectedType, filteredCategories, loadingInitial, setValue, watch]);

  const onSubmit = async (formData: TransactionPayload) => {
    setServerError('');
    const payload: TransactionPayload = {
      ...formData,
      amount: Number(formData.amount),
      categoryId: Number(formData.categoryId),
      description: formData.description?.trim() ?? '',
    };

    try {
      if (isEditing && id) {
        await transactionApi.update(Number(id), payload);
        showToast('Transaction updated successfully', 'success');
      } else {
        await transactionApi.create(payload);
        showToast('Transaction added successfully', 'success');
      }
      navigate('/transactions');
    } catch (err) {
      setServerError(extractErrorMessage(err, 'Failed to save transaction'));
    }
  };

  return (
    <div className="max-w-2xl mx-auto space-y-6">
      <div className="flex items-center gap-3">
        <Link
          to="/transactions"
          className="rounded-xl border border-slate-200 bg-white p-2 text-slate-600 hover:bg-slate-50"
          aria-label="Back to transactions"
        >
          <ArrowLeft className="h-4 w-4" />
        </Link>
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            {isEditing ? 'Edit Transaction' : 'Add Transaction'}
          </h1>
          <p className="text-sm text-slate-500">
            {isEditing
              ? 'Update transaction details below.'
              : 'Record a new income or expense transaction.'}
          </p>
        </div>
      </div>

      <div className="card p-6">
        {serverError && (
          <div className="mb-5 rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm font-medium text-rose-700">
            {serverError}
          </div>
        )}

        {loadingInitial ? (
          <div className="space-y-4 animate-pulse">
            <div className="h-10 rounded-xl bg-slate-100" />
            <div className="h-10 rounded-xl bg-slate-100" />
            <div className="h-10 rounded-xl bg-slate-100" />
          </div>
        ) : (
          <form onSubmit={handleSubmit(onSubmit)} className="space-y-5" noValidate>
            <div>
              <label className="block text-sm font-medium text-slate-700 mb-2">
                Transaction Type
              </label>
              <div className="grid grid-cols-2 gap-3">
                {(['EXPENSE', 'INCOME'] as TransactionType[]).map((txType) => {
                  const active = selectedType === txType;
                  return (
                    <button
                      key={txType}
                      type="button"
                      onClick={() => setValue('type', txType)}
                      className={`rounded-xl border px-4 py-2.5 text-sm font-semibold transition ${
                        active
                          ? txType === 'INCOME'
                            ? 'border-emerald-500 bg-emerald-50 text-emerald-700'
                            : 'border-rose-500 bg-rose-50 text-rose-700'
                          : 'border-slate-200 bg-white text-slate-600 hover:bg-slate-50'
                      }`}
                    >
                      {txType === 'INCOME' ? 'Income (+)' : 'Expense (-)'}
                    </button>
                  );
                })}
              </div>
              <input type="hidden" {...register('type', { required: 'Type is required' })} />
            </div>

            <div className="grid grid-cols-1 gap-4 sm:grid-cols-2">
              <div>
                <label htmlFor="amount" className="block text-sm font-medium text-slate-700 mb-1.5">
                  Amount (₹)
                </label>
                <input
                  id="amount"
                  type="number"
                  step="0.01"
                  min="0.01"
                  placeholder="0.00"
                  className="input-field"
                  {...register('amount', {
                    required: 'Amount is required',
                    valueAsNumber: true,
                    validate: (val) => (val > 0 ? true : 'Amount must be greater than 0'),
                  })}
                />
                {errors.amount && (
                  <p className="mt-1 text-xs font-medium text-rose-600">{errors.amount.message}</p>
                )}
              </div>

              <div>
                <label
                  htmlFor="transactionDate"
                  className="block text-sm font-medium text-slate-700 mb-1.5"
                >
                  Date
                </label>
                <input
                  id="transactionDate"
                  type="date"
                  className="input-field"
                  {...register('transactionDate', { required: 'Transaction date is required' })}
                />
                {errors.transactionDate && (
                  <p className="mt-1 text-xs font-medium text-rose-600">
                    {errors.transactionDate.message}
                  </p>
                )}
              </div>
            </div>

            <div>
              <label htmlFor="categoryId" className="block text-sm font-medium text-slate-700 mb-1.5">
                Category
              </label>
              <select
                id="categoryId"
                className="input-field"
                {...register('categoryId', {
                  required: 'Category is required',
                  valueAsNumber: true,
                })}
              >
                {filteredCategories.map((cat) => (
                  <option key={cat.id} value={cat.id}>
                    {cat.name}
                  </option>
                ))}
              </select>
              {errors.categoryId && (
                <p className="mt-1 text-xs font-medium text-rose-600">
                  {errors.categoryId.message}
                </p>
              )}
            </div>

            <div>
              <label
                htmlFor="description"
                className="block text-sm font-medium text-slate-700 mb-1.5"
              >
                Description
              </label>
              <input
                id="description"
                type="text"
                maxLength={255}
                placeholder="e.g. Groceries at BigBasket, Monthly Salary"
                className="input-field"
                {...register('description', {
                  maxLength: { value: 255, message: 'Description must not exceed 255 characters' },
                })}
              />
              {errors.description && (
                <p className="mt-1 text-xs font-medium text-rose-600">
                  {errors.description.message}
                </p>
              )}
            </div>

            <div className="flex items-center justify-end gap-3 pt-2">
              <Link to="/transactions" className="btn-secondary">
                Cancel
              </Link>
              <button type="submit" disabled={isSubmitting} className="btn-primary">
                <Save className="h-4 w-4" />
                {isSubmitting
                  ? 'Saving...'
                  : isEditing
                  ? 'Update Transaction'
                  : 'Save Transaction'}
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
}
