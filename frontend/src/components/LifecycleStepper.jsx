import React from 'react';
import {
  Clock,
  Layers,
  Scale,
  CheckCircle2,
  AlertTriangle,
  Truck,
  CreditCard,
  CheckCheck
} from 'lucide-react';

const STEPS = [
  { key: 'WINDOW_OPEN', label: '1. Window Open', icon: Clock, desc: 'Baskets Active' },
  { key: 'AGGREGATED_PENDING_VENDOR', label: '2. Aggregated', icon: Layers, desc: 'Manifest Ready' },
  { key: 'NEGOTIATING', label: '3. Negotiating', icon: Scale, desc: '3 Attempts' },
  { key: 'PRICE_LOCKED', label: '4. Price Locked', icon: CheckCircle2, desc: 'Binding Final Price' },
  { key: 'OUT_FOR_DELIVERY', label: '5. Out for Delivery', icon: Truck, desc: 'Dispatched' },
  { key: 'DELIVERED_PENDING_PAYMENT', label: '6. Delivered', icon: CreditCard, desc: 'Pending Payment' },
  { key: 'COMPLETED', label: '7. Completed', icon: CheckCheck, desc: 'All Invoices Paid' },
];

export const LifecycleStepper = ({ currentStatus }) => {
  const getStepIndex = (status) => {
    if (status === 'ADMIN_INTERVENTION_REQUIRED') return 2.5; // between NEGOTIATING and PRICE_LOCKED
    const idx = STEPS.findIndex(s => s.key === status);
    return idx >= 0 ? idx : 0;
  };

  const currentIndex = getStepIndex(currentStatus);
  const isEscalated = currentStatus === 'ADMIN_INTERVENTION_REQUIRED';

  const formatStatus = (status) => {
    switch (status) {
      case 'WINDOW_OPEN': return 'Window Open';
      case 'AGGREGATED_PENDING_VENDOR': return 'Aggregated • Pending Quote';
      case 'NEGOTIATING': return 'Negotiating With Vendor';
      case 'PRICE_LOCKED': return 'Price Locked';
      case 'OUT_FOR_DELIVERY': return 'Out For Delivery';
      case 'DELIVERED_PENDING_PAYMENT': return 'Delivered • Pending Payment';
      case 'COMPLETED': return 'Completed';
      case 'ADMIN_INTERVENTION_REQUIRED': return 'Admin Intervention Required';
      default: return status;
    }
  };

  return (
    <div className="bg-white rounded-2xl border border-slate-200/80 p-5 shadow-sm">
      <div className="flex items-center justify-between mb-4">
        <div>
          <span className="text-xs font-bold uppercase tracking-wider text-slate-500">Group Buying State Machine</span>
          <h3 className="text-base font-bold text-slate-800 flex items-center gap-2 mt-0.5">
            Current Stage:
            <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-xs font-semibold ${
              isEscalated
                ? 'bg-amber-100 text-amber-800 border border-amber-300'
                : currentStatus === 'COMPLETED'
                ? 'bg-emerald-100 text-emerald-800 border border-emerald-300'
                : 'bg-brand-50 text-brand-700 border border-brand-200'
            }`}>
              {formatStatus(currentStatus)}
            </span>
          </h3>
        </div>
        {isEscalated && (
          <div className="flex items-center gap-1.5 px-3 py-1 bg-amber-50 border border-amber-200 rounded-lg text-amber-800 text-xs font-semibold animate-pulse">
            <AlertTriangle className="w-4 h-4 text-amber-600" />
            Vendor Rejected 3 Rounds - Escalated to Admin
          </div>
        )}
      </div>

      <div className="relative">
        {/* Progress bar line */}
        <div className="hidden md:block absolute top-1/2 left-4 right-4 h-1 -translate-y-1/2 bg-slate-100 rounded-full z-0">
          <div
            className={`h-full transition-all duration-500 rounded-full ${
              isEscalated ? 'bg-amber-500' : 'bg-brand-500'
            }`}
            style={{
              width: `${Math.min(100, (Math.max(0, currentIndex) / (STEPS.length - 1)) * 100)}%`
            }}
          />
        </div>

        {/* Steps */}
        <div className="grid grid-cols-2 sm:grid-cols-4 md:grid-cols-7 gap-3 relative z-10">
          {STEPS.map((step, idx) => {
            const Icon = step.icon;
            const isCompleted = currentIndex > idx;
            const isCurrent = currentIndex === idx;
            const isPending = currentIndex < idx;

            let badgeStyle = 'bg-slate-100 text-slate-400 border-slate-200';
            if (isCompleted) {
              badgeStyle = 'bg-brand-500 text-white border-brand-500 shadow-sm';
            } else if (isCurrent) {
              badgeStyle = 'bg-white text-brand-600 border-brand-500 ring-4 ring-brand-100 shadow-md';
            }

            return (
              <div key={step.key} className="flex flex-col items-center text-center p-2 rounded-xl bg-slate-50/50 md:bg-transparent">
                <div className={`w-10 h-10 rounded-full border-2 flex items-center justify-center transition-all ${badgeStyle}`}>
                  <Icon className="w-5 h-5" />
                </div>
                <div className="mt-2">
                  <p className={`text-xs font-bold leading-tight ${isCurrent ? 'text-brand-700' : isCompleted ? 'text-slate-800' : 'text-slate-400'}`}>
                    {step.label}
                  </p>
                  <p className="text-[10px] text-slate-400 font-medium mt-0.5 hidden sm:block">
                    {step.desc}
                  </p>
                </div>
              </div>
            );
          })}
        </div>
      </div>
    </div>
  );
};
