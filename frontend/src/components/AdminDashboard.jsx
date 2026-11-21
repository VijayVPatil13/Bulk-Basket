import React, { useState, useEffect } from 'react';
import { api } from '../api/client';
import {
  Plus,
  Layers,
  Scale,
  AlertTriangle,
  CheckCircle2,
  Users,
  DollarSign,
  TrendingDown,
  ShoppingBag,
  Clock,
  ArrowRight,
  ShieldAlert,
  Truck
} from 'lucide-react';
import { CreateWindowModal } from './CreateWindowModal';
import { AddCatalogItemModal } from './AddCatalogItemModal';

export const AdminDashboard = ({ selectedWindow, onWindowRefresh }) => {
  const [windows, setWindows] = useState([]);
  const [manifest, setManifest] = useState(null);
  const [negotiation, setNegotiation] = useState(null);
  const [invoices, setInvoices] = useState([]);
  const [delivery, setDelivery] = useState(null);
  const [allOrders, setAllOrders] = useState([]);

  const [isCreateModalOpen, setIsCreateModalOpen] = useState(false);
  const [isAddCatalogModalOpen, setIsAddCatalogModalOpen] = useState(false);

  // Admin finalize state
  const [adminFinalPrice, setAdminFinalPrice] = useState('');
  const [finalizing, setFinalizing] = useState(false);
  const [actionError, setActionError] = useState('');
  const [actionSuccess, setActionSuccess] = useState('');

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
      case 'ADMIN_INTERVENTION_REQUIRED': return 'Admin Intervention Required';
      default: return st || 'Pending';
    }
  };

  const loadWindowData = async () => {
    if (!selectedWindow?.id) return;
    try {
      // 1. Manifest
      try {
        const mRes = await api.getManifest(selectedWindow.id);
        setManifest(mRes.data);
      } catch (e) {}

      // 2. Negotiation State
      try {
        const nRes = await api.getNegotiationState(selectedWindow.id);
        setNegotiation(nRes.data);
      } catch (e) {
        setNegotiation(null);
      }

      // 3. Delivery
      try {
        const dRes = await api.getDelivery(selectedWindow.id);
        setDelivery(dRes.data);
      } catch (e) {}

      // 4. Invoices
      try {
        const iRes = await api.getWindowInvoices(selectedWindow.id);
        setInvoices(iRes.data);
      } catch (e) {}

      // 5. All Orders
      try {
        const oRes = await api.getWindowAllOrders(selectedWindow.id);
        setAllOrders(oRes.data);
      } catch (e) {}

    } catch (err) {
      console.error('Error loading admin window data', err);
    }
  };

  useEffect(() => {
    loadWindowData();
  }, [selectedWindow?.id, selectedWindow?.status]);

  const handleAggregate = async () => {
    setActionError('');
    setActionSuccess('');
    try {
      await api.aggregateWindow(selectedWindow.id);
      setActionSuccess('Window closed and demand aggregated successfully! Sent to Vendor manifest.');
      onWindowRefresh();
    } catch (err) {
      setActionError(err.response?.data?.error || err.message || 'Failed to aggregate window');
    }
  };

  const handleAdminFinalize = async (e) => {
    e.preventDefault();
    if (!adminFinalPrice || isNaN(adminFinalPrice)) return;
    setFinalizing(true);
    setActionError('');
    setActionSuccess('');
    try {
      await api.adminFinalize(selectedWindow.id, parseFloat(adminFinalPrice));
      setActionSuccess(`Price successfully finalized and locked at ${formatINR(adminFinalPrice)}! Resident invoices generated.`);
      setAdminFinalPrice('');
      onWindowRefresh();
      loadWindowData();
    } catch (err) {
      setActionError(err.response?.data?.error || err.message || 'Failed to finalize price');
    } finally {
      setFinalizing(false);
    }
  };

  const isWindowOpen = selectedWindow?.status === 'WINDOW_OPEN';
  const isEscalated = selectedWindow?.status === 'ADMIN_INTERVENTION_REQUIRED';
  const isPriceLocked = selectedWindow?.status === 'PRICE_LOCKED';

  return (
    <div className="space-y-6">
      {/* Top Action Bar */}
      <div className="flex flex-wrap items-center justify-between gap-4 bg-white p-5 rounded-2xl border border-slate-200/80 shadow-xs">
        <div>
          <span className="text-xs font-bold uppercase tracking-wider text-indigo-600">Admin Control Console</span>
          <h2 className="text-xl font-extrabold text-slate-900 mt-0.5">
            {selectedWindow?.title || 'Community Grocery Window'}
          </h2>
          <p className="text-xs text-slate-500 mt-1">
            Window ID #{selectedWindow?.id} • Max Margin Cap: {selectedWindow?.maxMarginPercent}%
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-2.5">
          <button
            onClick={() => setIsAddCatalogModalOpen(true)}
            className="inline-flex items-center gap-1.5 px-3.5 py-2 rounded-xl text-xs font-bold bg-slate-100 hover:bg-slate-200 text-slate-700 transition"
          >
            <Plus className="w-3.5 h-3.5" /> Add Catalog Item
          </button>
          <button
            onClick={() => setIsCreateModalOpen(true)}
            className="inline-flex items-center gap-1.5 px-4 py-2 rounded-xl text-xs font-bold bg-indigo-600 hover:bg-indigo-700 text-white shadow-sm transition"
          >
            <Plus className="w-3.5 h-3.5" /> New Window
          </button>
        </div>
      </div>

      {actionError && (
        <div className="p-4 bg-rose-50 border border-rose-200 text-rose-800 rounded-xl text-xs font-bold flex items-center justify-between">
          <span>{actionError}</span>
          <button onClick={() => setActionError('')} className="text-rose-500 hover:text-rose-700">✕</button>
        </div>
      )}

      {actionSuccess && (
        <div className="p-4 bg-emerald-50 border border-emerald-200 text-emerald-800 rounded-xl text-xs font-bold flex items-center justify-between">
          <span>{actionSuccess}</span>
          <button onClick={() => setActionSuccess('')} className="text-emerald-500 hover:text-emerald-700">✕</button>
        </div>
      )}

      {/* Metrics Row */}
      <div className="grid grid-cols-1 sm:grid-cols-2 lg:grid-cols-4 gap-4">
        <div className="p-4 rounded-2xl bg-white border border-slate-200/80 shadow-xs">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-slate-500">Resident Participants</span>
            <Users className="w-4 h-4 text-indigo-500" />
          </div>
          <p className="text-2xl font-extrabold text-slate-900 mt-2">
            {selectedWindow?.participantCount || 0}
          </p>
          <p className="text-[11px] text-slate-400 mt-1">Active community flats participating</p>
        </div>

        <div className="p-4 rounded-2xl bg-white border border-slate-200/80 shadow-xs">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-slate-500">Retail Total</span>
            <span className="text-base font-bold text-brand-600">₹</span>
          </div>
          <p className="text-2xl font-extrabold text-slate-900 mt-2">
            {formatINR(selectedWindow?.baselineGrandTotal || manifest?.baselineGrandTotal || 0)}
          </p>
          <p className="text-[11px] text-slate-400 mt-1">Consolidated catalog retail value</p>
        </div>

        <div className="p-4 rounded-2xl bg-white border border-slate-200/80 shadow-xs">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-slate-500">Final Agreed Price</span>
            <CheckCircle2 className="w-4 h-4 text-emerald-600" />
          </div>
          <p className="text-2xl font-extrabold text-slate-900 mt-2">
            {selectedWindow?.finalPrice ? formatINR(selectedWindow.finalPrice) : 'Pending'}
          </p>
          <p className="text-[11px] text-slate-400 mt-1">
            {selectedWindow?.finalPrice && selectedWindow?.baselineGrandTotal
              ? `${(((selectedWindow.finalPrice - selectedWindow.baselineGrandTotal) / selectedWindow.baselineGrandTotal) * 100).toFixed(1)}% vs retail total`
              : 'Awaiting agreement'}
          </p>
        </div>

        <div className="p-4 rounded-2xl bg-white border border-slate-200/80 shadow-xs">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold text-slate-500">Total Units Aggregated</span>
            <ShoppingBag className="w-4 h-4 text-amber-500" />
          </div>
          <p className="text-2xl font-extrabold text-slate-900 mt-2">
            {manifest?.totalQuantitySum || selectedWindow?.totalItemsCount || 0}
          </p>
          <p className="text-[11px] text-slate-400 mt-1">{manifest?.distinctSkuCount || 0} distinct grocery SKUs</p>
        </div>
      </div>

      {/* WINDOW_OPEN Stage: Aggregate Window Callout */}
      {isWindowOpen && (
        <div className="bg-gradient-to-r from-indigo-500/10 via-brand-500/10 to-emerald-500/10 border-2 border-indigo-200 p-6 rounded-2xl shadow-xs">
          <div className="flex flex-col md:flex-row items-start md:items-center justify-between gap-4">
            <div>
              <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-bold bg-indigo-100 text-indigo-800 mb-2">
                <Clock className="w-3.5 h-3.5" /> Stage 1: Demand Collection Open
              </span>
              <h3 className="text-lg font-bold text-slate-900">Ready to aggregate community orders?</h3>
              <p className="text-xs text-slate-600 mt-1 max-w-xl">
                Closing the window will lock resident baskets, consolidate identical SKUs into a wholesale manifest, compute the baseline total, and notify the vendor to submit their asking quote.
              </p>
            </div>
            <button
              onClick={handleAggregate}
              className="px-6 py-3 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white font-extrabold text-sm shadow-md hover:shadow-indigo-500/25 transition flex items-center gap-2 shrink-0"
            >
              <Layers className="w-4 h-4" />
              <span>Close &amp; Aggregate Window</span>
            </button>
          </div>
        </div>
      )}

      {/* ESCALATION / ADMIN INTERVENTION REQUIRED PANEL */}
      {isEscalated && (
        <div className="bg-amber-50 border-2 border-amber-300 rounded-2xl p-6 shadow-sm">
          <div className="flex items-start gap-3">
            <div className="w-10 h-10 rounded-xl bg-amber-500 text-white flex items-center justify-center shrink-0">
              <ShieldAlert className="w-6 h-6" />
            </div>
            <div className="flex-1">
              <h3 className="text-base font-extrabold text-amber-950">
                Action Required: Vendor Rejected 3 Negotiation Rounds
              </h3>
              <p className="text-xs text-amber-800 mt-1">
                The automated negotiation engine completed all 3 counter-offer rounds without reaching an agreement. As Building Admin, you have the authority to review the audit trail and enter a binding final agreed price.
              </p>

              {/* Full Audit Trail Table */}
              <div className="mt-4 bg-white rounded-xl border border-amber-200 overflow-hidden shadow-2xs">
                <div className="px-4 py-2.5 bg-amber-100/60 border-b border-amber-200 flex items-center justify-between">
                  <span className="text-xs font-bold text-amber-900">Negotiation Round Audit Log</span>
                  <span className="text-[11px] font-semibold text-amber-700">Retail Total: {formatINR(negotiation?.baselineGrandTotal || 0)}</span>
                </div>
                {/* Wholesale Guidance Metrics */}
                <div className="grid grid-cols-2 md:grid-cols-4 gap-3 p-3 bg-slate-50 border-b border-amber-100 text-xs">
                  <div>
                    <span className="text-[10px] font-bold text-slate-400 uppercase">Retail Total</span>
                    <p className="font-bold text-slate-700">{formatINR(negotiation?.baselineGrandTotal || 0)}</p>
                  </div>
                  <div>
                    <span className="text-[10px] font-bold text-emerald-600 uppercase">Starting Wholesale Offer (-30%)</span>
                    <p className="font-extrabold text-emerald-800">{formatINR(negotiation?.vendorTargetStartPrice || (negotiation?.baselineGrandTotal || 0) * 0.70)}</p>
                  </div>
                  <div>
                    <span className="text-[10px] font-bold text-indigo-600 uppercase">Maximum Negotiation Limit (-10%)</span>
                    <p className="font-extrabold text-indigo-800">{formatINR(negotiation?.maxAcceptablePrice || (negotiation?.baselineGrandTotal || 0) * 0.90)}</p>
                  </div>
                  <div>
                    <span className="text-[10px] font-bold text-rose-500 uppercase">Vendor Asking Price</span>
                    <p className="font-extrabold text-rose-800">{formatINR(negotiation?.vendorInitialPrice || 0)}</p>
                  </div>
                </div>
                <div className="divide-y divide-slate-100 text-xs">
                  {negotiation?.auditHistory?.map((audit) => (
                    <div key={audit.id} className="p-3 flex items-center justify-between">
                      <div>
                        <span className="font-bold text-slate-800">Attempt {audit.attemptNumber}:</span>
                        <span className="ml-2 text-slate-500">{audit.notes?.replaceAll('$', '₹')}</span>
                      </div>
                      <div className="flex items-center gap-2">
                        <span className="font-extrabold text-slate-900">{formatINR(audit.counterOfferAmount)}</span>
                        <span className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                          audit.vendorAction === 'REJECTED' ? 'bg-rose-100 text-rose-800' : 'bg-slate-100 text-slate-700'
                        }`}>
                          {audit.vendorAction}
                        </span>
                      </div>
                    </div>
                  ))}
                </div>
              </div>

              {/* Admin Override Form */}
              <form onSubmit={handleAdminFinalize} className="mt-4 flex flex-wrap items-center gap-3">
                <div className="relative">
                  <span className="absolute left-3 top-1/2 -translate-y-1/2 text-slate-400 font-bold">₹</span>
                  <input
                    type="number"
                    step="0.01"
                    min="1"
                    required
                    value={adminFinalPrice}
                    onChange={(e) => setAdminFinalPrice(e.target.value)}
                    placeholder="₹ e.g. 2800.00"
                    className="pl-7 pr-3 py-2.5 rounded-xl border border-amber-300 text-sm font-bold text-slate-900 focus:outline-none focus:ring-2 focus:ring-amber-500/40 w-64 bg-white"
                  />
                </div>
                <button
                  type="submit"
                  disabled={finalizing}
                  className="px-5 py-2.5 rounded-xl bg-amber-600 hover:bg-amber-700 text-white font-bold text-xs shadow-sm transition disabled:opacity-50"
                >
                  {finalizing ? 'Finalizing...' : 'Lock Binding Price'}
                </button>
              </form>
            </div>
          </div>
        </div>
      )}

      {/* Live Negotiation Monitor Panel */}
      {negotiation && negotiation.status !== 'AGGREGATED_PENDING_VENDOR' && (
        <div className="bg-white rounded-2xl border border-slate-200/80 p-5 shadow-xs">
          <div className="flex items-center justify-between mb-4">
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-slate-500">Negotiation Engine Status</span>
              <h3 className="text-base font-bold text-slate-900 mt-0.5 flex items-center gap-2">
                <Scale className="w-4 h-4 text-indigo-600" />
                Live Round Tracking
              </h3>
            </div>
            <span className="text-xs font-bold px-3 py-1 bg-slate-100 text-slate-700 rounded-full">
              Status: {formatStatus(negotiation.status)}
            </span>
          </div>

          <div className="grid grid-cols-2 md:grid-cols-4 gap-4 mb-4">
            <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200/60">
              <span className="text-[11px] font-bold text-slate-500 uppercase">Retail Total</span>
              <p className="text-lg font-extrabold text-slate-900 mt-1">{formatINR(negotiation.baselineGrandTotal)}</p>
            </div>
            <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200/60">
              <span className="text-[11px] font-bold text-emerald-600 uppercase">Starting Offer (-30%) / Limit (-10%)</span>
              <p className="text-sm font-extrabold text-slate-900 mt-1.5">
                {formatINR(negotiation.vendorTargetStartPrice || (negotiation.baselineGrandTotal * 0.70))} - {formatINR(negotiation.maxAcceptablePrice || (negotiation.baselineGrandTotal * 0.90))}
              </p>
            </div>
            <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200/60">
              <span className="text-[11px] font-bold text-slate-500 uppercase">Vendor Asking Price</span>
              <p className="text-lg font-extrabold text-slate-900 mt-1">
                {negotiation.vendorInitialPrice ? formatINR(negotiation.vendorInitialPrice) : 'Pending'}
              </p>
            </div>
            <div className="p-3.5 rounded-xl bg-slate-50 border border-slate-200/60">
              <span className="text-[11px] font-bold text-slate-500 uppercase">Active / Final Agreed Price</span>
              <p className="text-lg font-extrabold text-brand-700 mt-1">
                {negotiation.finalPrice ? `${formatINR(negotiation.finalPrice)} (Agreed)` : negotiation.currentCounterOffer ? `${formatINR(negotiation.currentCounterOffer)} (Attempt ${negotiation.currentAttempt})` : 'N/A'}
              </p>
            </div>
          </div>
        </div>
      )}

      {/* Consolidated SKU Manifest Breakdown */}
      {manifest && manifest.items && (
        <div className="bg-white rounded-2xl border border-slate-200/80 p-5 shadow-xs">
          <div className="flex items-center justify-between mb-4">
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-slate-500">Aggregated Manifest</span>
              <h3 className="text-base font-bold text-slate-900 mt-0.5">
                Consolidated Wholesale Item Quantities
              </h3>
            </div>
            <span className="text-xs font-bold text-slate-500">
              {manifest.items.length} SKUs Aggregated
            </span>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-50 text-slate-500 uppercase font-bold border-b border-slate-200/60">
                <tr>
                  <th className="py-2.5 px-3">Item / SKU</th>
                  <th className="py-2.5 px-3">Category</th>
                  <th className="py-2.5 px-3">Unit</th>
                  <th className="py-2.5 px-3">Retail Unit Price</th>
                  <th className="py-2.5 px-3">Total Aggregated Qty</th>
                  <th className="py-2.5 px-3 text-right">Total Retail Cost</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 text-slate-700">
                {manifest.items.map((sku) => (
                  <tr key={sku.catalogItemId} className="hover:bg-slate-50/50">
                    <td className="py-2.5 px-3 font-bold text-slate-900">{sku.name}</td>
                    <td className="py-2.5 px-3">
                      <span className="px-2 py-0.5 rounded-full bg-slate-100 text-slate-600 font-medium">
                        {sku.category}
                      </span>
                    </td>
                    <td className="py-2.5 px-3 text-slate-500">{sku.unit}</td>
                    <td className="py-2.5 px-3">{formatINR(sku.unitBasePrice)}</td>
                    <td className="py-2.5 px-3 font-extrabold text-brand-700">{sku.totalQuantity}</td>
                    <td className="py-2.5 px-3 font-extrabold text-slate-900 text-right">
                      {formatINR(sku.totalBasePrice)}
                    </td>
                  </tr>
                ))}
              </tbody>
              <tfoot className="bg-slate-50 font-extrabold text-slate-900 border-t border-slate-200">
                <tr>
                  <td colSpan="4" className="py-3 px-3 uppercase text-slate-500 text-[11px]">
                    Consolidated Retail Total
                  </td>
                  <td className="py-3 px-3 text-brand-700">{manifest.totalQuantitySum} units</td>
                  <td className="py-3 px-3 text-right text-base text-brand-700">
                    {formatINR(manifest.baselineGrandTotal)}
                  </td>
                </tr>
              </tfoot>
            </table>
          </div>
        </div>
      )}

      {/* Community Fulfillment & Resident Invoices */}
      {invoices.length > 0 && (
        <div className="bg-white rounded-2xl border border-slate-200/80 p-5 shadow-xs">
          <div className="flex items-center justify-between mb-4">
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-slate-500">Community Fulfillment</span>
              <h3 className="text-base font-bold text-slate-900 mt-0.5 flex items-center gap-2">
                <Truck className="w-4 h-4 text-brand-600" />
                Resident Invoices &amp; Payment Settlement
              </h3>
            </div>
            <div className="text-right">
              <span className="text-xs font-bold px-2.5 py-1 rounded-full bg-slate-100 text-slate-700">
                Delivery: {delivery?.status === 'OUT_FOR_DELIVERY' ? 'Out for Delivery' : delivery?.status === 'DELIVERED_PENDING_PAYMENT' ? 'Delivered' : (delivery?.status || formatStatus(selectedWindow?.status))}
              </span>
            </div>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-50 text-slate-500 uppercase font-bold border-b border-slate-200/60">
                <tr>
                  <th className="py-2.5 px-3">Resident</th>
                  <th className="py-2.5 px-3">Email</th>
                  <th className="py-2.5 px-3">Retail Subtotal</th>
                  <th className="py-2.5 px-3">Prorated Final Share</th>
                  <th className="py-2.5 px-3">Payment Status</th>
                  <th className="py-2.5 px-3">Reference</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100 text-slate-700">
                {invoices.map((inv) => (
                  <tr key={inv.id} className="hover:bg-slate-50/50">
                    <td className="py-2.5 px-3 font-bold text-slate-900">{inv.residentName || 'Resident'}</td>
                    <td className="py-2.5 px-3 text-slate-500">{inv.residentEmail}</td>
                    <td className="py-2.5 px-3">{formatINR(inv.baseTotal)}</td>
                    <td className="py-2.5 px-3 font-extrabold text-slate-900">
                      {formatINR(inv.proratedFinalShare)}
                    </td>
                    <td className="py-2.5 px-3">
                      <span className={`inline-flex items-center px-2 py-0.5 rounded-full text-[10px] font-bold ${
                        inv.status === 'PAID'
                          ? 'bg-emerald-100 text-emerald-800'
                          : 'bg-amber-100 text-amber-800'
                      }`}>
                        {inv.status}
                      </span>
                    </td>
                    <td className="py-2.5 px-3 font-mono text-[11px] text-slate-400">
                      {inv.paymentReference || '—'}
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Modals */}
      <CreateWindowModal
        isOpen={isCreateModalOpen}
        onClose={() => setIsCreateModalOpen(false)}
        onCreated={() => {
          onWindowRefresh();
          loadWindowData();
        }}
      />

      <AddCatalogItemModal
        isOpen={isAddCatalogModalOpen}
        onClose={() => setIsAddCatalogModalOpen(false)}
        onCreated={() => {
          loadWindowData();
        }}
      />
    </div>
  );
};
