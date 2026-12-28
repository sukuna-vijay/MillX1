import React, { createContext, useContext, useState, useEffect, useCallback } from 'react';

const SyncContext = createContext(null);

export function SyncProvider({ children }) {
  const [syncTick, setSyncTick] = useState(0);
  const [lastSyncedAt, setLastSyncedAt] = useState(() => new Date());
  const [isOnline, setIsOnline] = useState(() => navigator.onLine);

  const triggerSync = useCallback(() => {
    setSyncTick((t) => t + 1);
    setLastSyncedAt(new Date());
  }, []);

  useEffect(() => {
    const onOnline = () => {
      setIsOnline(true);
      triggerSync();
    };
    const onOffline = () => setIsOnline(false);
    const onFocus = () => triggerSync();
    const onVisibility = () => {
      if (document.visibilityState === 'visible') {
        triggerSync();
      }
    };

    window.addEventListener('online', onOnline);
    window.addEventListener('offline', onOffline);
    window.addEventListener('focus', onFocus);
    document.addEventListener('visibilitychange', onVisibility);

    // Automatic 10-second background sync when tab is visible
    const interval = setInterval(() => {
      if (document.visibilityState === 'visible' && navigator.onLine) {
        triggerSync();
      }
    }, 10000);

    return () => {
      window.removeEventListener('online', onOnline);
      window.removeEventListener('offline', onOffline);
      window.removeEventListener('focus', onFocus);
      document.removeEventListener('visibilitychange', onVisibility);
      clearInterval(interval);
    };
  }, [triggerSync]);

  return (
    <SyncContext.Provider value={{ syncTick, lastSyncedAt, isOnline, triggerSync }}>
      {children}
    </SyncContext.Provider>
  );
}

export function useSync() {
  const ctx = useContext(SyncContext);
  if (!ctx) throw new Error('useSync must be used inside SyncProvider');
  return ctx;
}
