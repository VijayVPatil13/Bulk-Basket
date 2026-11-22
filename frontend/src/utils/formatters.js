export const formatStatusLabel = (status) => {
  if (!status) return '';
  switch (status) {
    case 'WINDOW_OPEN':
      return 'Window Open';
    case 'AGGREGATED_PENDING_VENDOR':
      return 'Awaiting Vendor Quote';
    case 'NEGOTIATING':
      return 'Negotiating';
    case 'PRICE_LOCKED':
      return 'Price Locked';
    case 'ADMIN_INTERVENTION_REQUIRED':
      return 'Admin Review Required';
    case 'OUT_FOR_DELIVERY':
      return 'Out for Delivery';
    case 'DELIVERED_PENDING_PAYMENT':
      return 'Delivered - Payment Pending';
    case 'COMPLETED':
      return 'Completed';
    default:
      return String(status)
        .split('_')
        .map((w) => w.charAt(0).toUpperCase() + w.slice(1).toLowerCase())
        .join(' ');
  }
};

export const formatINR = (val) => {
  const num = typeof val === 'number' ? val : parseFloat(val) || 0;
  return `₹${num.toLocaleString('en-IN', { minimumFractionDigits: 2, maximumFractionDigits: 2 })}`;
};
