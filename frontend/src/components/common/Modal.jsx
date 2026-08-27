import React, { useEffect } from 'react';
import { X } from 'lucide-react';
import { cn } from '../../utils/cn';

export function Modal({
  isOpen,
  onClose,
  title,
  description,
  children,
  maxWidth = 'max-w-xl',
  showCloseButton = true,
  className,
}) {
  // Close on Escape key press
  useEffect(() => {
    const handleKeyDown = (e) => {
      if (e.key === 'Escape' && isOpen) {
        onClose();
      }
    };

    if (isOpen) {
      document.body.style.overflow = 'hidden';
      window.addEventListener('keydown', handleKeyDown);
    }

    return () => {
      document.body.style.overflow = 'unset';
      window.removeEventListener('keydown', handleKeyDown);
    };
  }, [isOpen, onClose]);

  if (!isOpen) return null;

  return (
    <div className="fixed inset-0 z-50 overflow-y-auto">
      {/* Backdrop */}
      <div
        className="fixed inset-0 bg-slate-900/60 backdrop-blur-sm transition-opacity animate-in fade-in duration-200"
        onClick={onClose}
        aria-hidden="true"
      />

      {/* Centering Wrapper with vertical scrolling support */}
      <div className="flex min-h-full items-start sm:items-center justify-center p-3 sm:p-6 my-auto">
        {/* Dialog Box */}
        <div
          className={cn(
            'relative w-full bg-white rounded-2xl shadow-2xl border border-slate-100/80 z-10 text-left my-4 sm:my-8',
            'max-h-[90vh] flex flex-col',
            'transform transition-all animate-in zoom-in-95 duration-200',
            maxWidth,
            className
          )}
          role="dialog"
          aria-modal="true"
        >
          {/* Modal Header */}
          <div className="flex items-start justify-between p-5 sm:p-6 pb-4 border-b border-slate-100 shrink-0">
            <div className="pr-4">
              {title && (
                <h3 className="text-lg sm:text-xl font-bold text-slate-900 tracking-tight">
                  {title}
                </h3>
              )}
              {description && (
                <p className="mt-1 text-xs sm:text-sm text-slate-500">
                  {description}
                </p>
              )}
            </div>
            {showCloseButton && (
              <button
                onClick={onClose}
                className="rounded-xl p-1.5 text-slate-400 hover:bg-slate-100 hover:text-slate-600 transition-colors shrink-0"
                aria-label="Close modal"
              >
                <X className="h-5 w-5" />
              </button>
            )}
          </div>

          {/* Modal Body (smooth scrollable) */}
          <div className="p-5 sm:p-6 overflow-y-auto flex-1">{children}</div>
        </div>
      </div>
    </div>
  );
}

export function ModalFooter({ children, className }) {
  return (
    <div
      className={cn(
        'mt-6 flex flex-col-reverse sm:flex-row sm:justify-end gap-2.5 pt-4 border-t border-slate-100 shrink-0',
        className
      )}
    >
      {children}
    </div>
  );
}

export default Modal;
