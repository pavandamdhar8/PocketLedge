import { useCallback, useEffect, useState } from 'react';
import { useForm } from 'react-hook-form';
import { Plus, Pencil, Trash2, Tags, X } from 'lucide-react';
import { categoryApi } from '../api/categoryApi';
import { extractErrorMessage } from '../api/axiosClient';
import { useToast } from '../context/ToastContext';
import { ConfirmDialog } from '../components/ConfirmDialog';
import { SkeletonRows } from '../components/Skeleton';
import type { Category, CategoryPayload, TransactionType } from '../types';

export function CategoriesPage() {
  const { showToast } = useToast();
  const [categories, setCategories] = useState<Category[]>([]);
  const [loading, setLoading] = useState(true);
  const [error, setError] = useState('');

  const [modalOpen, setModalOpen] = useState(false);
  const [editing, setEditing] = useState<Category | null>(null);
  const [formError, setFormError] = useState('');

  const [deleteTarget, setDeleteTarget] = useState<Category | null>(null);
  const [isDeleting, setIsDeleting] = useState(false);

  const {
    register,
    reset,
    handleSubmit,
    formState: { errors, isSubmitting },
  } = useForm<CategoryPayload>();

  const loadCategories = useCallback(async () => {
    setLoading(true);
    setError('');
    try {
      const data = await categoryApi.list();
      setCategories(data);
    } catch (err) {
      setError(extractErrorMessage(err, 'Failed to load categories'));
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    loadCategories();
  }, [loadCategories]);

  const openCreateModal = (defaultType: TransactionType = 'EXPENSE') => {
    setEditing(null);
    setFormError('');
    reset({ name: '', type: defaultType });
    setModalOpen(true);
  };

  const openEditModal = (cat: Category) => {
    setEditing(cat);
    setFormError('');
    reset({ name: cat.name, type: cat.type });
    setModalOpen(true);
  };

  const onSubmit = async (data: CategoryPayload) => {
    setFormError('');
    try {
      if (editing) {
        await categoryApi.update(editing.id, { name: data.name.trim(), type: data.type });
        showToast('Category updated', 'success');
      } else {
        await categoryApi.create({ name: data.name.trim(), type: data.type });
        showToast('Category created', 'success');
      }
      setModalOpen(false);
      loadCategories();
    } catch (err) {
      setFormError(extractErrorMessage(err, 'Failed to save category'));
    }
  };

  const handleConfirmDelete = async () => {
    if (!deleteTarget) return;
    setIsDeleting(true);
    try {
      await categoryApi.remove(deleteTarget.id);
      showToast('Category deleted', 'success');
      setDeleteTarget(null);
      loadCategories();
    } catch (err) {
      showToast(extractErrorMessage(err, 'Cannot delete category'), 'error');
      setDeleteTarget(null);
    } finally {
      setIsDeleting(false);
    }
  };

  const expenseCategories = categories.filter((c) => c.type === 'EXPENSE');
  const incomeCategories = categories.filter((c) => c.type === 'INCOME');

  const renderGroup = (title: string, items: Category[], groupType: TransactionType) => (
    <div className="card p-5 space-y-4">
      <div className="flex items-center justify-between">
        <div>
          <h2 className="text-base font-semibold text-slate-900">{title}</h2>
          <p className="text-xs text-slate-500">{items.length} categories</p>
        </div>
        <button
          type="button"
          onClick={() => openCreateModal(groupType)}
          className="btn-secondary py-1.5 px-3 text-xs"
        >
          <Plus className="h-3.5 w-3.5" />
          Add {groupType === 'EXPENSE' ? 'Expense' : 'Income'}
        </button>
      </div>

      {items.length === 0 ? (
        <div className="py-8 text-center text-sm text-slate-500">
          <Tags className="mx-auto h-7 w-7 text-slate-300 mb-2" />
          No categories found.
        </div>
      ) : (
        <div className="divide-y divide-slate-100">
          {items.map((cat) => (
            <div key={cat.id} className="flex items-center justify-between py-3">
              <div className="flex items-center gap-2.5">
                <span className="text-sm font-medium text-slate-800">{cat.name}</span>
                {cat.isDefault && (
                  <span className="rounded-full bg-slate-100 px-2 py-0.5 text-[11px] font-medium text-slate-600">
                    Default
                  </span>
                )}
              </div>
              <div className="flex items-center gap-1">
                <button
                  type="button"
                  onClick={() => openEditModal(cat)}
                  className="rounded-lg p-1.5 text-slate-400 hover:bg-indigo-50 hover:text-indigo-600"
                  aria-label="Edit category"
                >
                  <Pencil className="h-4 w-4" />
                </button>
                <button
                  type="button"
                  onClick={() => setDeleteTarget(cat)}
                  className="rounded-lg p-1.5 text-slate-400 hover:bg-rose-50 hover:text-rose-600"
                  aria-label="Delete category"
                >
                  <Trash2 className="h-4 w-4" />
                </button>
              </div>
            </div>
          ))}
        </div>
      )}
    </div>
  );

  return (
    <div className="space-y-6">
      <div className="flex flex-col gap-4 sm:flex-row sm:items-center sm:justify-between">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">Categories</h1>
          <p className="text-sm text-slate-500">
            Organize your income sources and spending categories.
          </p>
        </div>
        <button type="button" onClick={() => openCreateModal('EXPENSE')} className="btn-primary">
          <Plus className="h-4 w-4" />
          New Category
        </button>
      </div>

      {error && (
        <div className="rounded-xl border border-rose-200 bg-rose-50 px-4 py-3 text-sm font-medium text-rose-700">
          {error}
        </div>
      )}

      {loading ? (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          <div className="card p-5">
            <SkeletonRows rows={5} />
          </div>
          <div className="card p-5">
            <SkeletonRows rows={4} />
          </div>
        </div>
      ) : (
        <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
          {renderGroup('Expense Categories', expenseCategories, 'EXPENSE')}
          {renderGroup('Income Categories', incomeCategories, 'INCOME')}
        </div>
      )}

      {modalOpen && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 p-4 backdrop-blur-sm">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-xl border border-slate-200">
            <div className="flex items-center justify-between mb-4">
              <h2 className="text-lg font-bold text-slate-900">
                {editing ? 'Edit Category' : 'Create Category'}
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
                <label htmlFor="cat-name" className="block text-sm font-medium text-slate-700 mb-1">
                  Category Name
                </label>
                <input
                  id="cat-name"
                  type="text"
                  placeholder="e.g. Subscriptions"
                  className="input-field"
                  {...register('name', {
                    required: 'Category name is required',
                    minLength: { value: 2, message: 'Must be at least 2 characters' },
                    maxLength: { value: 60, message: 'Must not exceed 60 characters' },
                  })}
                />
                {errors.name && <p className="mt-1 text-xs text-rose-600">{errors.name.message}</p>}
              </div>

              <div>
                <label htmlFor="cat-type" className="block text-sm font-medium text-slate-700 mb-1">
                  Category Type
                </label>
                <select id="cat-type" className="input-field" {...register('type', { required: true })}>
                  <option value="EXPENSE">EXPENSE</option>
                  <option value="INCOME">INCOME</option>
                </select>
              </div>

              <div className="flex justify-end gap-3 pt-2">
                <button type="button" onClick={() => setModalOpen(false)} className="btn-secondary">
                  Cancel
                </button>
                <button type="submit" disabled={isSubmitting} className="btn-primary">
                  {isSubmitting ? 'Saving...' : editing ? 'Update Category' : 'Create Category'}
                </button>
              </div>
            </form>
          </div>
        </div>
      )}

      <ConfirmDialog
        isOpen={Boolean(deleteTarget)}
        title="Delete Category"
        message={`Delete "${deleteTarget?.name}"? Categories already linked to transactions or budgets cannot be deleted.`}
        isSubmitting={isDeleting}
        onConfirm={handleConfirmDelete}
        onCancel={() => setDeleteTarget(null)}
      />
    </div>
  );
}
