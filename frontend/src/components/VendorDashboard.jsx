import React, { useState, useEffect } from 'react';
import { api } from '../api/client';
import {
  Store,
  Layers,
  Scale,
  CheckCircle2,
  XCircle,
  Truck,
  PackageCheck,
  AlertTriangle,
  Clock,
  ArrowRight,
  ShieldCheck
} from 'lucide-react';

export const VendorDashboard = ({ selectedWindow, onWindowRefresh }) => {
  const [manifest, setManifest] = useState(null);
  const [negotiation, setNegotiation] = useState(null);
  const [delivery, setDelivery] = useState(null);

  // Quote input
  const [vendorQuotePrice, setVendorQuotePrice] = useState('');
  const [submittingQuote, setSubmittingQuote] = useState(false);

  // Counter-offer response
  const [responding, setResponding] = useState(false);

  // Delivery update
  const [deliveryNotes, setDeliveryNotes] = useState('Bulk shipment dispatched from central distribution hub.');
  const [updatingDelivery, setUpdatingDelivery] = useState(false);

  const [errorMsg, setErrorMsg] = useState('');
  const [successMsg, setSuccessMsg] = useState('');

  const formatINR = (val) => {
    const num = typeof val === 'number' ? val : parseFloat(val) || 0;
    return `₹${num.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
  };

  const loadData = async () => {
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

    } catch (err) {
      console.error('Error loading vendor dashboard data', err);
    }
  };

  useEffect(() => {
    loadData();
  }, [selectedWindow?.id, selectedWindow?.status]);

  const handleSubmitQuote = async (e) => {
    e.preventDefault();
    if (!vendorQuotePrice || isNaN(vendorQuotePrice)) return;
    setSubmittingQuote(true);
    setErrorMsg('');
    setSuccessMsg('');
    try {
      const res = await api.submitQuote(selectedWindow.id, parseFloat(vendorQuotePrice));
      setNegotiation(res.data);
      setSuccessMsg(`Quote of ${formatINR(vendorQuotePrice)} submitted successfully!`);
      setVendorQuotePrice('');
      onWindowRefresh();
      loadData();
    } catch (err) {
      setErrorMsg(err.response?.data?.error || err.message || 'Failed to submit quote');
    } finally {
      setSubmittingQuote(false);
    }
  };

  const handleRespondCounterOffer = async (action) => {
    setResponding(true);
    setErrorMsg('');
    setSuccessMsg('');
    try {
      const res = await api.respondCounterOffer(selectedWindow.id, action);
      setNegotiation(res.data);
      if (action === 'ACCEPT') {
        setSuccessMsg(`Counter-offer accepted! Price locked at ${formatINR(res.data.finalPrice)}.`);
      } else {
        setSuccessMsg(`Counter-offer rejected. ${res.data.status === 'ADMIN_INTERVENTION_REQUIRED' ? 'Escalated to Building Admin.' : 'Proceeding to next round.'}`);
      }
      onWindowRefresh();
      loadData();
    } catch (err) {
      setErrorMsg(err.response?.data?.error || err.message || 'Failed to respond to offer');
    } finally {
      setResponding(false);
    }
  };

  const handleUpdateDelivery = async (newStatus) => {
    setUpdatingDelivery(true);
    setErrorMsg('');
    setSuccessMsg('');
    try {
      const res = await api.updateDeliveryStatus(selectedWindow.id, newStatus, deliveryNotes);
      setDelivery(res.data);
      const displayStatus = newStatus === 'OUT_FOR_DELIVERY' ? 'Out for Delivery' : newStatus === 'DELIVERED_PENDING_PAYMENT' ? 'Delivered' : newStatus;
      setSuccessMsg(`Delivery status updated to ${displayStatus}!`);
      onWindowRefresh();
      loadData();
    } catch (err) {
      setErrorMsg(err.response?.data?.error || err.message || 'Failed to update delivery');
    } finally {
      setUpdatingDelivery(false);
    }
  };

  const status = selectedWindow?.status;
  const isAggregatedPending = status === 'AGGREGATED_PENDING_VENDOR';
  const isNegotiating = status === 'NEGOTIATING';
  const isPriceLocked = status === 'PRICE_LOCKED';
  const isOutForDelivery = status === 'OUT_FOR_DELIVERY';
  const isDelivered = status === 'DELIVERED_PENDING_PAYMENT';
  const isCompleted = status === 'COMPLETED';

  const baselineTotal = manifest?.baselineGrandTotal || selectedWindow?.baselineGrandTotal || 0;
  const communityOfferPrice = negotiation?.vendorTargetStartPrice || manifest?.vendorTargetStartPrice || (baselineTotal * 0.70);
  const maxPayablePrice = negotiation?.maxAcceptablePrice || manifest?.maxAcceptablePrice || (baselineTotal * 0.90);

  const formatWindowStatus = (st) => {
    switch (st) {
      case 'WINDOW_OPEN': return 'Window Open';
      case 'AGGREGATED_PENDING_VENDOR': return 'Aggregated • Pending Quote';
      case 'NEGOTIATING': return 'Negotiation in Progress';
      case 'PRICE_LOCKED': return 'Price Locked';
      case 'OUT_FOR_DELIVERY': return 'Out For Delivery';
      case 'DELIVERED_PENDING_PAYMENT': return 'Delivered • Pending Payment';
      case 'COMPLETED': return 'Completed';
      case 'ADMIN_INTERVENTION_REQUIRED': return 'Admin Escalation';
      default: return st || 'Pending';
    }
  };

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="bg-white rounded-2xl border border-slate-200/80 p-5 shadow-xs flex flex-wrap items-center justify-between gap-4">
        <div>
          <span className="text-xs font-bold uppercase tracking-wider text-amber-600">Vendor Wholesale Portal</span>
          <h2 className="text-xl font-extrabold text-slate-900 mt-0.5">
            {selectedWindow?.title || 'Community Wholesale Manifest'}
          </h2>
          <p className="text-xs text-slate-500 mt-1">
            Window ID #{selectedWindow?.id} • Window Status: <span className="font-bold text-slate-800">{formatWindowStatus(status)}</span>
          </p>
        </div>

        <div className="flex flex-wrap items-center gap-4 sm:gap-6">
          <div className="text-right bg-amber-50 px-3.5 py-1.5 rounded-xl border border-amber-200">
            <span className="text-[10px] font-extrabold text-amber-800 uppercase">Community Offer Price</span>
            <p className="text-xl font-black text-amber-900">
              {formatINR(communityOfferPrice)}
            </p>
          </div>
          <div className="text-right bg-slate-50 px-3.5 py-1.5 rounded-xl border border-slate-200">
            <span className="text-[10px] font-bold text-slate-500 uppercase">Maximum Payable Price</span>
            <p className="text-xl font-black text-slate-800">
              {formatINR(maxPayablePrice)}
            </p>
          </div>
        </div>
      </div>

      {errorMsg && (
        <div className="p-4 bg-rose-50 border border-rose-200 text-rose-800 rounded-xl text-xs font-bold flex items-center justify-between">
          <span>{errorMsg}</span>
          <button onClick={() => setErrorMsg('')} className="text-rose-500 hover:text-rose-700">✕</button>
        </div>
      )}

      {successMsg && (
        <div className="p-4 bg-emerald-50 border border-emerald-200 text-emerald-800 rounded-xl text-xs font-bold flex items-center justify-between">
          <span>{successMsg}</span>
          <button onClick={() => setSuccessMsg('')} className="text-emerald-500 hover:text-emerald-700">✕</button>
        </div>
      )}

      {/* STAGE 1: SUBMIT INITIAL QUOTE */}
      {isAggregatedPending && (
        <div className="bg-gradient-to-r from-amber-500/10 via-orange-500/10 to-amber-500/5 border-2 border-amber-300 rounded-2xl p-6 shadow-xs">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-6">
            <div>
              <span className="inline-flex items-center gap-1.5 px-2.5 py-0.5 rounded-full text-xs font-bold bg-amber-100 text-amber-800 mb-2">
                <Store className="w-3.5 h-3.5" /> Stage 2: Wholesale Quote Awaited
              </span>
              <h3 className="text-lg font-extrabold text-slate-900">
                Submit Your Asking Price
              </h3>
              <p className="text-xs text-slate-600 mt-1 max-w-xl">
                The community is willing to pay <strong>{formatINR(communityOfferPrice)}</strong> for this bulk order (with a maximum limit of <strong>{formatINR(maxPayablePrice)}</strong> after 3 negotiation rounds). Quotes at or below our offer price lock immediately; higher quotes will enter up to 3 automated counter-offer rounds.
              </p>
            </div>

            <form onSubmit={handleSubmitQuote} className="flex items-center gap-2.5 shrink-0">
              <div className="relative">
                <span className="absolute left-3.5 top-1/2 -translate-y-1/2 text-slate-400 font-bold">₹</span>
                <input
                  type="number"
                  step="0.01"
                  min="1"
                  required
                  placeholder="₹ e.g. 2500.00"
                  value={vendorQuotePrice}
                  onChange={(e) => setVendorQuotePrice(e.target.value)}
                  className="pl-8 pr-3 py-2.5 rounded-xl border border-amber-300 text-sm font-extrabold text-slate-900 focus:outline-none focus:ring-2 focus:ring-amber-500/40 w-48 bg-white"
                />
              </div>
              <button
                type="submit"
                disabled={submittingQuote}
                className="px-5 py-2.5 rounded-xl bg-amber-600 hover:bg-amber-700 text-white font-bold text-xs shadow-sm transition disabled:opacity-50"
              >
                {submittingQuote ? 'Submitting...' : 'Submit Asking Price'}
              </button>
            </form>
          </div>
        </div>
      )}

      {/* STAGE 2: 3-ATTEMPT INTERACTIVE NEGOTIATION ENGINE */}
      {isNegotiating && negotiation && (
        <div className="bg-white rounded-2xl border-2 border-indigo-200 p-6 shadow-sm">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 pb-4 border-b border-slate-100">
            <div>
              <div className="flex items-center gap-2 mb-1">
                <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-indigo-100 text-indigo-800 flex items-center gap-1">
                  <Scale className="w-3.5 h-3.5" /> Attempt {negotiation.currentAttempt} of 3
                </span>
                <span className="text-xs text-slate-500 font-semibold">
                  Maximum Payable Price: {formatINR(maxPayablePrice)}
                </span>
              </div>
              <h3 className="text-lg font-extrabold text-slate-900">
                Automated Counter-Offer Proposed by Bulk Basket Engine
              </h3>
              <p className="text-xs text-slate-500 mt-0.5">
                Community Offer Price: {formatINR(communityOfferPrice)} • Maximum Payable Price: {formatINR(maxPayablePrice)}
              </p>
            </div>

            <div className="flex items-center gap-4">
              <div className="text-right">
                <span className="text-[10px] uppercase font-bold text-slate-400">Current Counter-Offer</span>
                <p className="text-2xl font-black text-indigo-700">
                  {formatINR(negotiation.currentCounterOffer)}
                </p>
              </div>

              <div className="flex items-center gap-2">
                <button
                  disabled={responding}
                  onClick={() => handleRespondCounterOffer('ACCEPT')}
                  className="px-4 py-2.5 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white font-bold text-xs shadow-sm flex items-center gap-1.5 transition disabled:opacity-50"
                >
                  <CheckCircle2 className="w-4 h-4" />
                  <span>Accept Offer</span>
                </button>
                <button
                  disabled={responding}
                  onClick={() => handleRespondCounterOffer('REJECT')}
                  className="px-4 py-2.5 rounded-xl bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200 font-bold text-xs flex items-center gap-1.5 transition disabled:opacity-50"
                >
                  <XCircle className="w-4 h-4" />
                  <span>Reject Offer</span>
                </button>
              </div>
            </div>
          </div>

          {/* Past Rounds Audit History */}
          {negotiation.auditHistory && negotiation.auditHistory.length > 0 && (
            <div className="mt-4">
              <h4 className="text-xs font-bold uppercase tracking-wider text-slate-500 mb-2">Round History</h4>
              <div className="space-y-2">
                {negotiation.auditHistory.map((audit) => (
                  <div
                    key={audit.id}
                    className="p-3 rounded-xl bg-slate-50 border border-slate-200/60 flex items-center justify-between text-xs"
                  >
                    <div>
                      <span className="font-bold text-slate-800">Attempt {audit.attemptNumber}:</span>
                      <span className="text-slate-600 ml-2">{audit.notes?.replaceAll('$', '₹')}</span>
                    </div>
                    <div className="flex items-center gap-2">
                      <span className="font-extrabold text-slate-900">{formatINR(audit.counterOfferAmount)}</span>
                      <span className={`px-2 py-0.5 rounded text-[10px] font-bold ${
                        audit.vendorAction === 'ACCEPTED'
                          ? 'bg-emerald-100 text-emerald-800'
                          : audit.vendorAction === 'REJECTED'
                          ? 'bg-rose-100 text-rose-800'
                          : 'bg-amber-100 text-amber-800'
                      }`}>
                        {audit.vendorAction}
                      </span>
                    </div>
                  </div>
                ))}
              </div>
            </div>
          )}
        </div>
      )}

      {/* STAGE 3: FULFILLMENT & DISPATCH CONTROLS */}
      {(isPriceLocked || isOutForDelivery || isDelivered || isCompleted) && (
        <div className="bg-white rounded-2xl border-2 border-emerald-200 p-6 shadow-xs">
          <div className="flex flex-col md:flex-row md:items-center justify-between gap-4 mb-4">
            <div>
              <div className="flex items-center gap-2 mb-1">
                <span className="px-2.5 py-0.5 rounded-full text-xs font-bold bg-emerald-100 text-emerald-800 flex items-center gap-1">
                  <ShieldCheck className="w-3.5 h-3.5" /> Final Agreed Price: {formatINR(selectedWindow?.finalPrice)}
                </span>
                <span className="text-xs font-semibold text-slate-500">
                  Delivery: {delivery?.status === 'OUT_FOR_DELIVERY' ? 'Out for Delivery' : delivery?.status === 'DELIVERED_PENDING_PAYMENT' ? 'Delivered' : (delivery?.status || formatWindowStatus(status))}
                </span>
              </div>
              <h3 className="text-lg font-extrabold text-slate-900">
                Bulk Order Fulfillment &amp; Delivery Management
              </h3>
            </div>

            {/* Action Buttons */}
            <div>
              {isPriceLocked && (
                <button
                  disabled={updatingDelivery}
                  onClick={() => handleUpdateDelivery('OUT_FOR_DELIVERY')}
                  className="px-5 py-2.5 rounded-xl bg-indigo-600 hover:bg-indigo-700 text-white font-bold text-xs shadow-sm flex items-center gap-2 transition"
                >
                  <Truck className="w-4 h-4" />
                  <span>Dispatch Bulk Order (Mark Out for Delivery)</span>
                </button>
              )}

              {isOutForDelivery && (
                <button
                  disabled={updatingDelivery}
                  onClick={() => handleUpdateDelivery('DELIVERED_PENDING_PAYMENT')}
                  className="px-5 py-2.5 rounded-xl bg-emerald-600 hover:bg-emerald-700 text-white font-bold text-xs shadow-sm flex items-center gap-2 transition"
                >
                  <PackageCheck className="w-4 h-4" />
                  <span>Confirm Delivery (Mark Delivered)</span>
                </button>
              )}

              {(isDelivered || isCompleted) && (
                <div className="px-4 py-2 rounded-xl bg-emerald-50 border border-emerald-200 text-emerald-800 text-xs font-bold flex items-center gap-2">
                  <PackageCheck className="w-4 h-4 text-emerald-600" />
                  <span>Delivery Complete • {isCompleted ? 'All Invoices Settled' : 'Awaiting Resident Payment'}</span>
                </div>
              )}
            </div>
          </div>

          {/* Delivery Details & Invoice Progress */}
          {delivery && (
            <div className="grid grid-cols-2 sm:grid-cols-4 gap-3 pt-4 border-t border-slate-100 text-xs">
              <div className="p-3 bg-slate-50 rounded-xl">
                <span className="text-slate-400 font-bold uppercase text-[10px]">Total Invoices</span>
                <p className="text-base font-extrabold text-slate-900 mt-1">{delivery.totalInvoices}</p>
              </div>
              <div className="p-3 bg-slate-50 rounded-xl">
                <span className="text-slate-400 font-bold uppercase text-[10px]">Paid Invoices</span>
                <p className="text-base font-extrabold text-emerald-700 mt-1">{delivery.paidInvoicesCount}</p>
              </div>
              <div className="p-3 bg-slate-50 rounded-xl">
                <span className="text-slate-400 font-bold uppercase text-[10px]">Amount Collected</span>
                <p className="text-base font-extrabold text-slate-900 mt-1">{formatINR(delivery.totalCollectedAmount)}</p>
              </div>
              <div className="p-3 bg-slate-50 rounded-xl">
                <span className="text-slate-400 font-bold uppercase text-[10px]">Total Receivable</span>
                <p className="text-base font-extrabold text-slate-900 mt-1">{formatINR(delivery.totalInvoicedAmount)}</p>
              </div>
            </div>
          )}
        </div>
      )}

      {/* CONSOLIDATED BULK GROCERY MANIFEST TABLE */}
      {manifest && manifest.items && (
        <div className="bg-white rounded-2xl border border-slate-200/80 p-5 shadow-xs">
          <div className="flex items-center justify-between mb-4">
            <div>
              <span className="text-xs font-bold uppercase tracking-wider text-slate-500">Bulk Order Specification</span>
              <h3 className="text-base font-bold text-slate-900 mt-0.5">
                Consolidated Wholesale Manifest Breakdown
              </h3>
            </div>
            <span className="text-xs font-bold px-2.5 py-1 bg-slate-100 text-slate-700 rounded-full">
              {manifest.items.length} Distinct SKUs
            </span>
          </div>

          <div className="overflow-x-auto">
            <table className="w-full text-left text-xs">
              <thead className="bg-slate-50 text-slate-500 uppercase font-bold border-b border-slate-200/60">
                <tr>
                  <th className="py-2.5 px-3">Item / SKU</th>
                  <th className="py-2.5 px-3">Category</th>
                  <th className="py-2.5 px-3">Unit</th>
                  <th className="py-2.5 px-3 text-right">Total Consolidated Units</th>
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
                    <td className="py-2.5 px-3 font-extrabold text-amber-700 text-sm text-right">
                      {sku.totalQuantity}
                    </td>
                  </tr>
                ))}
              </tbody>
              <tfoot className="bg-slate-50 font-extrabold text-slate-900 border-t border-slate-200">
                <tr>
                  <td colSpan="3" className="py-3 px-3 uppercase text-slate-500 text-[11px]">
                    Total Consolidated Quantity
                  </td>
                  <td className="py-3 px-3 text-right text-base text-amber-700">
                    {manifest.totalQuantitySum} total units
                  </td>
                </tr>
              </tfoot>
            </table>
          </div>
        </div>
      )}
    </div>
  );
};
