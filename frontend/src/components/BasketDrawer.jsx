import React from 'react';
import { X, Trash2, Plus, Minus, ShoppingBag, ArrowRight } from 'lucide-react';

export const BasketDrawer = ({
  isOpen,
  onClose,
  basket,
  windowStatus,
  onUpdateQuantity,
}) => {
  if (!isOpen) return null;

  const isWindowOpen = windowStatus === 'WINDOW_OPEN';

  const formatINR = (val) => {
    const num = typeof val === 'number' ? val : parseFloat(val) || 0;
    return `₹${num.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  };

  return (
    <div className="fixed inset-0 z-50 overflow-hidden">
      <div className="absolute inset-0 bg-slate-900/40 backdrop-blur-xs transition-opacity" onClick={onClose} />

      <div className="fixed inset-y-0 right-0 max-w-full flex pl-10">
        <div className="w-screen max-w-md bg-white shadow-2xl flex flex-col">
          {/* Header */}
          <div className="p-5 border-b border-slate-100 flex items-center justify-between">
            <div className="flex items-center gap-2.5">
              <div className="w-9 h-9 rounded-xl bg-brand-50 text-brand-600 flex items-center justify-center">
                <ShoppingBag className="w-5 h-5" />
              </div>
              <div>
                <h3 className="text-base font-bold text-slate-900">My Grocery Basket</h3>
                <p className="text-xs text-slate-500">
                  {basket?.items?.length || 0} items selected
                </p>
              </div>
            </div>
            <button
              onClick={onClose}
              className="p-1.5 rounded-lg text-slate-400 hover:text-slate-600 hover:bg-slate-100"
            >
              <X className="w-5 h-5" />
            </button>
          </div>

          {/* Window Status Banner */}
          <div className={`px-5 py-2 text-xs font-medium border-b ${
            isWindowOpen
              ? 'bg-emerald-50 text-emerald-800 border-emerald-100'
              : 'bg-amber-50 text-amber-800 border-amber-100'
          }`}>
            {isWindowOpen
              ? 'Window is OPEN: You can add and edit items freely.'
              : 'Basket is locked for wholesale aggregation.'}
          </div>

          {/* Items List */}
          <div className="flex-1 overflow-y-auto p-5 space-y-3">
            {!basket || !basket.items || basket.items.length === 0 ? (
              <div className="text-center py-12">
                <ShoppingBag className="w-12 h-12 text-slate-300 mx-auto mb-3" />
                <p className="text-sm font-semibold text-slate-700">Your basket is empty</p>
                <p className="text-xs text-slate-400 mt-1">Select items from the grocery catalog to add them.</p>
              </div>
            ) : (
              basket.items.map((item) => (
                <div
                  key={item.id}
                  className="p-3.5 rounded-xl border border-slate-200/80 bg-slate-50/50 flex items-center justify-between gap-3"
                >
                  <div className="flex-1 min-w-0">
                    <p className="text-sm font-bold text-slate-800 truncate">{item.catalogItemName}</p>
                    <p className="text-xs text-slate-400">
                      {formatINR(item.unitPrice)} / {item.unit}
                    </p>
                    <p className="text-xs font-bold text-brand-600 mt-1">
                      Subtotal: {formatINR(item.totalBasePrice || 0)}
                    </p>
                  </div>

                  {isWindowOpen ? (
                    <div className="flex items-center gap-2">
                      <div className="flex items-center border border-slate-200 rounded-lg bg-white overflow-hidden shadow-2xs">
                        <button
                          onClick={() => onUpdateQuantity(item.catalogItemId, item.quantity - 1)}
                          className="p-1.5 text-slate-500 hover:bg-slate-100 active:scale-95 transition"
                        >
                          <Minus className="w-3.5 h-3.5" />
                        </button>
                        <span className="px-2.5 text-xs font-bold text-slate-800">
                          {item.quantity}
                        </span>
                        <button
                          onClick={() => onUpdateQuantity(item.catalogItemId, item.quantity + 1)}
                          className="p-1.5 text-slate-500 hover:bg-slate-100 active:scale-95 transition"
                        >
                          <Plus className="w-3.5 h-3.5" />
                        </button>
                      </div>

                      <button
                        onClick={() => onUpdateQuantity(item.catalogItemId, 0)}
                        className="p-1.5 text-slate-400 hover:text-rose-600 rounded-lg hover:bg-rose-50 transition"
                        title="Remove item"
                      >
                        <Trash2 className="w-4 h-4" />
                      </button>
                    </div>
                  ) : (
                    <span className="text-xs font-bold px-2 py-1 bg-slate-200 text-slate-700 rounded">
                      Qty: {item.quantity}
                    </span>
                  )}
                </div>
              ))
            )}
          </div>

          {/* Footer Total */}
          {basket && basket.items && basket.items.length > 0 && (
            <div className="p-5 border-t border-slate-100 bg-slate-50">
              <div className="flex items-center justify-between mb-3">
                <span className="text-xs font-bold uppercase tracking-wider text-slate-500">
                  Retail Subtotal
                </span>
                <span className="text-lg font-extrabold text-slate-900">
                  {formatINR(basket.residentBaseTotal || 0)}
                </span>
              </div>
              <p className="text-[11px] text-slate-500 leading-relaxed mb-3">
                Once the ordering window closes, your basket will be aggregated with your neighbors to unlock wholesale bulk pricing discounts!
              </p>
              <button
                onClick={onClose}
                className="w-full py-2.5 rounded-xl bg-brand-600 hover:bg-brand-700 text-white font-bold text-xs shadow-sm flex items-center justify-center gap-2"
              >
                <span>Continue Shopping</span>
                <ArrowRight className="w-4 h-4" />
              </button>
            </div>
          )}
        </div>
      </div>
    </div>
  );
};
