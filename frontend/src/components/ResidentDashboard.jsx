import React, { useState, useEffect } from 'react';
import { api } from '../api/client';
import { useAuth } from '../context/AuthContext';
import {
  ShoppingBag,
  Plus,
  Minus,
  CheckCircle2,
  Clock,
  CreditCard,
  Truck,
  Sparkles,
  ArrowRight,
  TrendingDown,
  Layers,
  Scale
} from 'lucide-react';
import { BasketDrawer } from './BasketDrawer';

export const GROCERY_FALLBACK_IMAGES = {
  'Farm Brown Eggs': 'https://images.unsplash.com/photo-1582722872445-44dc5f7e3c8f?auto=format&fit=crop&w=600&q=80',
  'Organic Whole Milk': 'https://images.unsplash.com/photo-1550583724-b2692b85b150?auto=format&fit=crop&w=600&q=80',
  'Whole Wheat Sourdough Bread': 'https://images.unsplash.com/photo-1509440159596-0249088772ff?auto=format&fit=crop&w=600&q=80',
  'Hydroponic Spinach': 'https://images.unsplash.com/photo-1576045057995-568f588f82fb?auto=format&fit=crop&w=600&q=80',
  'Alphonso Mangoes': 'https://images.unsplash.com/photo-1553279768-865429fa0078?auto=format&fit=crop&w=600&q=80',
  'Basmati Royal Rice': 'https://images.unsplash.com/photo-1586201375761-83865001e31c?auto=format&fit=crop&w=600&q=80',
  'Cold-Pressed Sunflower Oil': 'https://images.unsplash.com/photo-1474979266404-7eaacbcd87c5?auto=format&fit=crop&w=600&q=80',
  'Organic Red Onions': 'https://images.unsplash.com/photo-1618512496248-a07fe83aa8cb?auto=format&fit=crop&w=600&q=80',
  'Fresh Roma Tomatoes': 'https://images.unsplash.com/photo-1592924357228-91a4daadcfea?auto=format&fit=crop&w=600&q=80',
  'Greek Natural Yogurt': 'https://images.unsplash.com/photo-1488477181946-6428a0291777?auto=format&fit=crop&w=600&q=80',
  'Potatoes': 'https://images.unsplash.com/photo-1518977676601-b53f82aba655?auto=format&fit=crop&w=600&q=80',
  'Potato': 'https://images.unsplash.com/photo-1518977676601-b53f82aba655?auto=format&fit=crop&w=600&q=80',
  'Farm Fresh Potatoes': 'https://images.unsplash.com/photo-1518977676601-b53f82aba655?auto=format&fit=crop&w=600&q=80',
  'Fresh Chicken Breast': 'https://images.unsplash.com/photo-1604503468506-a8da13d82791?auto=format&fit=crop&w=600&q=80',
  'Farm Fresh Chicken': 'https://images.unsplash.com/photo-1604503468506-a8da13d82791?auto=format&fit=crop&w=600&q=80',
  'Fresh Malai Paneer': 'https://images.unsplash.com/photo-1631452180519-c014fe946bc7?auto=format&fit=crop&w=600&q=80',
  'Paneer': 'https://images.unsplash.com/photo-1631452180519-c014fe946bc7?auto=format&fit=crop&w=600&q=80',
};

const DEFAULT_GROCERY_PLACEHOLDER = 'https://images.unsplash.com/photo-1542838132-92c53300491e?auto=format&fit=crop&w=600&q=80';

const resolveCatalogImage = (item) => {
  if (!item) return DEFAULT_GROCERY_PLACEHOLDER;
  const nameLower = (item.name || '').toLowerCase();
  if (nameLower.includes('egg')) {
    if (!item.imageUrl || item.imageUrl.includes('photo-1516467508483-a7212febe31a')) {
      return GROCERY_FALLBACK_IMAGES['Farm Brown Eggs'];
    }
  }
  if (nameLower.includes('potato')) {
    return GROCERY_FALLBACK_IMAGES['Potatoes'];
  }
  if (nameLower.includes('chicken')) {
    return GROCERY_FALLBACK_IMAGES['Fresh Chicken Breast'];
  }
  if (nameLower.includes('paneer')) {
    return GROCERY_FALLBACK_IMAGES['Fresh Malai Paneer'];
  }
  return item?.imageUrl || GROCERY_FALLBACK_IMAGES[item?.name] || DEFAULT_GROCERY_PLACEHOLDER;
};

export const ResidentDashboard = ({ selectedWindow, onWindowRefresh, onBasketChange }) => {
  const { user } = useAuth();
  const [catalog, setCatalog] = useState([]);
  const [selectedCategory, setSelectedCategory] = useState('All');
  const [basket, setBasket] = useState(null);
  const [isBasketOpen, setIsBasketOpen] = useState(false);
  const [invoices, setInvoices] = useState([]);
  const [negotiation, setNegotiation] = useState(null);
  const [paying, setPaying] = useState(false);
  const [paidReceipt, setPaidReceipt] = useState(null);
  const [errorMsg, setErrorMsg] = useState('');

  const formatINR = (val) => {
    const num = typeof val === 'number' ? val : parseFloat(val) || 0;
    return `₹${num.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  };

  const formatStatus = (st) => {
    switch (st) {
      case 'WINDOW_OPEN': return 'Window Open';
      case 'AGGREGATED_PENDING_VENDOR': return 'Aggregated • Pending Quote';
      case 'NEGOTIATING': return 'Negotiating With Vendor';
      case 'PRICE_LOCKED': return 'Price Locked';
      case 'OUT_FOR_DELIVERY': return 'Out For Delivery';
      case 'DELIVERED_PENDING_PAYMENT': return 'Delivered • Pending Payment';
      case 'COMPLETED': return 'Completed';
      case 'ADMIN_INTERVENTION_REQUIRED': return 'Admin Escalation';
      default: return st || 'Active';
    }
  };

  // Reset basket state immediately whenever the logged-in resident or selected window changes
  useEffect(() => {
    setBasket(null);
    setInvoices([]);
    setPaidReceipt(null);
    setErrorMsg('');
  }, [user?.id, selectedWindow?.id]);

  const loadData = async () => {
    try {
      // 1. Catalog
      const catRes = await api.getCatalog();
      setCatalog(catRes.data || []);

      if (selectedWindow?.id && user?.id) {
        // 2. Basket strictly for this user & window
        try {
          const bRes = await api.getMyBasket(selectedWindow.id);
          setBasket(bRes.data);
        } catch (e) {
          console.warn('Could not load basket for resident', user.id, e);
          setBasket({ windowId: selectedWindow.id, residentId: user.id, residentBaseTotal: 0, totalItems: 0, items: [] });
        }

        // 3. Negotiation State
        try {
          const nRes = await api.getNegotiationState(selectedWindow.id);
          setNegotiation(nRes.data);
        } catch (e) {
          setNegotiation(null);
        }
      } else {
        setBasket(null);
      }

      // 4. Invoices
      try {
        const iRes = await api.getMyInvoices();
        setInvoices(iRes.data || []);
      } catch (e) {
        setInvoices([]);
      }

    } catch (err) {
      console.error('Error loading resident dashboard', err);
    }
  };

  useEffect(() => {
    if (user?.id) {
      loadData();
    }
  }, [selectedWindow?.id, selectedWindow?.status, user?.id]);

  const handleUpdateQuantity = async (catalogItemId, quantity) => {
    if (!selectedWindow?.id) return;
    setErrorMsg('');
    try {
      await api.updateBasketItem(selectedWindow.id, catalogItemId, quantity);
      const bRes = await api.getMyBasket(selectedWindow.id);
      setBasket(bRes.data);
      if (onBasketChange) {
        onBasketChange();
      }
      onWindowRefresh();
    } catch (err) {
      setErrorMsg(err.response?.data?.error || err.message || 'Failed to update basket');
    }
  };

  const handlePayInvoice = async (invoiceId) => {
    setPaying(true);
    setErrorMsg('');
    try {
      const res = await api.payInvoice(invoiceId);
      setPaidReceipt(res.data.invoice);
      loadData();
      onWindowRefresh();
    } catch (err) {
      setErrorMsg(err.response?.data?.error || err.message || 'Payment failed');
    } finally {
      setPaying(false);
    }
  };

  const getItemQuantity = (catalogItemId) => {
    if (!basket || !basket.items || !Array.isArray(basket.items)) return 0;
    const item = basket.items.find((i) => i.catalogItemId === catalogItemId);
    return item ? item.quantity : 0;
  };

  const categories = ['All', ...Array.from(new Set(catalog.map((i) => i.category).filter(Boolean)))];
  const filteredCatalog = selectedCategory === 'All'
    ? catalog
    : catalog.filter((i) => i.category === selectedCategory);

  const isWindowOpen = selectedWindow?.status === 'WINDOW_OPEN';
  const isPriceLockedOrBeyond = [
    'PRICE_LOCKED',
    'OUT_FOR_DELIVERY',
    'DELIVERED_PENDING_PAYMENT',
    'COMPLETED'
  ].includes(selectedWindow?.status);
  const currentInvoice = invoices.find((i) => i.windowId === selectedWindow?.id);
  const isDelivered = selectedWindow?.status === 'DELIVERED_PENDING_PAYMENT' || selectedWindow?.status === 'COMPLETED';

  return (
    <div className="space-y-6">
      {/* Active Window Banner */}
      <div className="bg-gradient-to-r from-brand-600 via-emerald-600 to-teal-700 text-white rounded-2xl p-6 shadow-md relative overflow-hidden">
        <div className="relative z-10 flex flex-col md:flex-row md:items-center justify-between gap-4">
          <div>
            <div className="flex items-center gap-2 mb-1.5">
              <span className="px-2.5 py-0.5 rounded-full text-xs font-extrabold bg-white/20 backdrop-blur-xs text-white">
                {formatStatus(selectedWindow?.status) || 'NO ACTIVE WINDOW'}
              </span>
              <span className="text-xs text-brand-100 flex items-center gap-1">
                <Clock className="w-3.5 h-3.5" /> Closes: {selectedWindow?.endTime ? new Date(selectedWindow.endTime).toLocaleString() : 'N/A'}
              </span>
            </div>
            <h2 className="text-2xl font-black tracking-tight">{selectedWindow?.title || 'Community Ordering'}</h2>
            <p className="text-xs text-brand-100 mt-1 max-w-xl">
              Add your groceries to the community basket. As all flats order together, unit prices decrease through automated wholesale vendor negotiation!
            </p>
          </div>

          <div className="flex items-center gap-3">
            <button
              onClick={() => setIsBasketOpen(true)}
              className="px-5 py-3 rounded-xl bg-white text-brand-800 font-extrabold text-xs shadow-lg hover:bg-brand-50 transition flex items-center gap-2"
            >
              <ShoppingBag className="w-4 h-4 text-brand-600" />
              <span>My Basket ({formatINR(basket?.residentBaseTotal || 0)})</span>
            </button>
          </div>
        </div>
      </div>

      {errorMsg && (
        <div className="p-4 bg-rose-50 border border-rose-200 text-rose-800 rounded-xl text-xs font-bold flex items-center justify-between">
          <span>{errorMsg}</span>
          <button onClick={() => setErrorMsg('')} className="text-rose-500 hover:text-rose-700">✕</button>
        </div>
      )}

      {/* PRORATED INVOICE & SETTLEMENT CARD (Only when price is locked or beyond) */}
      {isPriceLockedOrBeyond && currentInvoice && (
        <div className="bg-white rounded-2xl border-2 border-emerald-300 p-6 shadow-xs">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-4">
            <div>
              <div className="flex items-center gap-2 mb-1">
                <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-bold bg-emerald-100 text-emerald-800">
                  <CheckCircle2 className="w-3.5 h-3.5 text-emerald-600" />
                  Wholesale Price Locked
                </span>
                <span className="text-xs text-slate-500 font-semibold">
                  Status: {currentInvoice.status}
                </span>
              </div>
              <h3 className="text-lg font-extrabold text-slate-900">Your Prorated Final Share</h3>
              <p className="text-xs text-slate-500 mt-0.5">
                Calculated proportionally from the final negotiated wholesale total.
              </p>
            </div>

            <div className="flex items-center gap-6">
              <div className="text-right">
                <span className="text-xs font-semibold text-slate-400 line-through">
                  Retail: {formatINR(currentInvoice.baseTotal)}
                </span>
                <p className="text-2xl font-black text-emerald-700">
                  {formatINR(currentInvoice.proratedFinalShare)}
                </p>
                <div className="flex items-center gap-1.5 justify-end">
                  <span className="text-[11px] font-bold text-emerald-600">
                    Multiplier: {currentInvoice.priceRatio}x
                  </span>
                  {currentInvoice.priceRatio && currentInvoice.priceRatio < 1 && (
                    <span className="px-1.5 py-0.5 rounded text-[10px] font-extrabold bg-emerald-100 text-emerald-800">
                      {Math.round((1 - currentInvoice.priceRatio) * 1000) / 10}% OFF
                    </span>
                  )}
                </div>
              </div>

              {currentInvoice.status === 'PAID' ? (
                <div className="px-4 py-2.5 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold flex items-center gap-2">
                  <CheckCircle2 className="w-4 h-4 text-emerald-600" />
                  <span>Paid • {currentInvoice.paymentReference}</span>
                </div>
              ) : (
                <button
                  disabled={!isDelivered || paying}
                  onClick={() => handlePayInvoice(currentInvoice.id)}
                  className={`px-5 py-3 rounded-xl font-extrabold text-xs shadow-sm flex items-center gap-2 transition ${isDelivered
                    ? 'bg-emerald-600 hover:bg-emerald-700 text-white cursor-pointer hover:shadow-emerald-500/25'
                    : 'bg-slate-100 text-slate-400 cursor-not-allowed border border-slate-200'
                    }`}
                  title={!isDelivered ? 'Payment unlocks once vendor marks bulk order delivered' : ''}
                >
                  <CreditCard className="w-4 h-4" />
                  <span>{paying ? 'Processing...' : isDelivered ? 'Pay Prorated Bill Now' : 'Pay After Delivery'}</span>
                </button>
              )}
            </div>
          </div>

          {!isDelivered && currentInvoice.status === 'UNPAID' && (
            <div className="mt-4 p-3 bg-amber-50 rounded-xl border border-amber-200 text-amber-800 text-xs flex items-center gap-2">
              <Truck className="w-4 h-4 text-amber-600 shrink-0" />
              <span>
                Your order is currently being fulfilled by the vendor. You will be able to settle your bill once the bulk delivery arrives at your building!
              </span>
            </div>
          )}
        </div>
      )}

      {/* LIVE NEGOTIATION TRACKER CARD */}
      {selectedWindow?.status === 'NEGOTIATING' && negotiation && (
        <div className="bg-white rounded-2xl border border-indigo-200 p-5 shadow-xs">
          <div className="flex items-center justify-between mb-3">
            <div className="flex items-center gap-2">
              <Scale className="w-4 h-4 text-indigo-600 animate-spin" />
              <h3 className="text-sm font-bold text-slate-900">
                Automated Price Negotiation in Progress
              </h3>
            </div>
            <span className="text-xs font-bold px-2.5 py-0.5 rounded-full bg-indigo-50 text-indigo-700">
              Attempt {negotiation.currentAttempt} of 3
            </span>
          </div>

          <div className="w-full bg-slate-100 rounded-full h-2.5 mb-2 overflow-hidden">
            <div
              className="bg-indigo-600 h-2.5 rounded-full transition-all duration-500"
              style={{ width: `${(negotiation.currentAttempt / 3) * 100}%` }}
            />
          </div>

          <p className="text-xs text-slate-500">
            Active Counter-Offer: <span className="font-bold text-slate-800">{formatINR(negotiation.currentCounterOffer)}</span>.
            Vendor is reviewing the offer. Your final bill will automatically adjust once accepted!
          </p>
        </div>
      )}

      {/* Catalog Category Filter */}
      <div className="flex flex-wrap items-center gap-2">
        {categories.map((cat) => (
          <button
            key={cat}
            onClick={() => setSelectedCategory(cat)}
            className={`px-3.5 py-1.5 rounded-xl text-xs font-bold transition ${selectedCategory === cat
              ? 'bg-slate-900 text-white shadow-xs'
              : 'bg-white text-slate-600 hover:bg-slate-100 border border-slate-200'
              }`}
          >
            {cat}
          </button>
        ))}
      </div>

      {/* Catalog Grid */}
      <div className="grid grid-cols-1 sm:grid-cols-2 md:grid-cols-3 lg:grid-cols-4 gap-4">
        {filteredCatalog.map((item) => {
          const qty = getItemQuantity(item.id);
          return (
            <div
              key={item.id}
              className="bg-white rounded-2xl border border-slate-200/80 overflow-hidden shadow-xs hover:shadow-md transition flex flex-col"
            >
              <div className="h-40 bg-slate-100 relative overflow-hidden">
                <img
                  src={resolveCatalogImage(item)}
                  alt={item.name}
                  onError={(e) => {
                    e.currentTarget.onerror = null;
                    e.currentTarget.src = resolveCatalogImage(item) || DEFAULT_GROCERY_PLACEHOLDER;
                  }}
                  className="w-full h-full object-cover"
                />
                <span className="absolute top-2 left-2 px-2 py-0.5 rounded-full bg-white/90 backdrop-blur-xs text-[10px] font-bold text-slate-700 shadow-2xs">
                  {item.category}
                </span>
              </div>

              <div className="p-4 flex-1 flex flex-col justify-between">
                <div>
                  <h4 className="text-sm font-bold text-slate-900 leading-snug">{item.name}</h4>
                  <p className="text-xs text-slate-400 mt-0.5">{item.unit}</p>
                  <p className="text-xs text-slate-500 line-clamp-2 mt-1.5">{item.description}</p>
                </div>

                <div className="mt-4 pt-3 border-t border-slate-100 flex items-center justify-between">
                  <div>
                    <span className="text-[10px] uppercase font-bold text-slate-400">Retail Unit Price</span>
                    <p className="text-base font-extrabold text-slate-900">
                      {formatINR(item.baseUnitPrice)}
                    </p>
                  </div>

                  {isWindowOpen ? (
                    qty > 0 ? (
                      <div className="flex items-center border border-slate-200 rounded-lg bg-slate-50 overflow-hidden">
                        <button
                          onClick={() => handleUpdateQuantity(item.id, qty - 1)}
                          className="p-1.5 text-slate-600 hover:bg-slate-200 transition"
                        >
                          <Minus className="w-3.5 h-3.5" />
                        </button>
                        <span className="px-2.5 text-xs font-bold text-slate-900">{qty}</span>
                        <button
                          onClick={() => handleUpdateQuantity(item.id, qty + 1)}
                          className="p-1.5 text-slate-600 hover:bg-slate-200 transition"
                        >
                          <Plus className="w-3.5 h-3.5" />
                        </button>
                      </div>
                    ) : (
                      <button
                        onClick={() => handleUpdateQuantity(item.id, 1)}
                        className="px-3 py-1.5 rounded-lg bg-brand-600 hover:bg-brand-700 text-white text-xs font-bold shadow-2xs transition flex items-center gap-1"
                      >
                        <Plus className="w-3.5 h-3.5" />
                        <span>Add</span>
                      </button>
                    )
                  ) : (
                    <span className="text-[11px] font-bold text-slate-400">Window Closed</span>
                  )}
                </div>
              </div>
            </div>
          );
        })}
      </div>

      {/* Basket Drawer */}
      <BasketDrawer
        isOpen={isBasketOpen}
        onClose={() => setIsBasketOpen(false)}
        basket={basket}
        windowStatus={selectedWindow?.status}
        onUpdateQuantity={handleUpdateQuantity}
      />

      {/* Instant Payment Receipt Modal */}
      {paidReceipt && (
        <div className="fixed inset-0 z-50 flex items-center justify-center bg-slate-900/50 backdrop-blur-xs p-4">
          <div className="bg-white rounded-2xl max-w-sm w-full p-6 text-center shadow-2xl border border-emerald-100">
            <div className="w-12 h-12 rounded-full bg-emerald-100 text-emerald-600 flex items-center justify-center mx-auto mb-3">
              <CheckCircle2 className="w-7 h-7" />
            </div>
            <h3 className="text-lg font-extrabold text-slate-900">Payment Confirmed!</h3>
            <p className="text-xs text-slate-500 mt-1">Your prorated grocery share has been settled.</p>

            <div className="my-4 p-3 bg-slate-50 rounded-xl text-xs space-y-1 text-left">
              <div className="flex justify-between">
                <span className="text-slate-400">Amount Paid:</span>
                <span className="font-extrabold text-slate-900">{formatINR(paidReceipt.proratedFinalShare)}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-400">Reference:</span>
                <span className="font-mono font-bold text-slate-700">{paidReceipt.paymentReference}</span>
              </div>
              <div className="flex justify-between">
                <span className="text-slate-400">Flat:</span>
                <span className="font-bold text-slate-700">{user?.flatNumber || 'Resident Flat'}</span>
              </div>
            </div>

            <button
              onClick={() => setPaidReceipt(null)}
              className="w-full py-2.5 rounded-xl bg-slate-900 hover:bg-slate-800 text-white font-bold text-xs shadow-sm"
            >
              Done
            </button>
          </div>
        </div>
      )}
    </div>
  );
};
