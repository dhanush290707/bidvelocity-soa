import React, { useState, useEffect, useCallback } from 'react';
import { api } from '../api/client';
import { X, Wallet, Plus, RefreshCw, CheckCircle2, AlertCircle, Lock, ArrowDownLeft, ArrowUpRight } from 'lucide-react';

export const WalletModal = ({ onClose }) => {
  const [wallet, setWallet] = useState(null);
  const [depositAmount, setDepositAmount] = useState('50000');
  const [isLoading, setIsLoading] = useState(true);
  const [isDepositing, setIsDepositing] = useState(false);
  const [confirmingAuctionId, setConfirmingAuctionId] = useState(null);
  const [message, setMessage] = useState(null);
  const [errorMsg, setErrorMsg] = useState(null);

  const loadWallet = useCallback(async () => {
    setIsLoading(true);
    setErrorMsg(null);
    try {
      const data = await api.wallets.getMyWallet();
      setWallet(data);
    } catch (err) {
      setErrorMsg(err.message || 'Failed to load wallet from Wallet Service');
    } finally {
      setIsLoading(false);
    }
  }, []);

  useEffect(() => {
    loadWallet();
  }, [loadWallet]);

  const handleDeposit = async (e) => {
    e.preventDefault();
    const amountNum = Number(depositAmount);
    if (!amountNum || amountNum < 1) return;

    setIsDepositing(true);
    setErrorMsg(null);
    setMessage(null);
    try {
      const key = `dep-${Date.now()}-${Math.floor(Math.random() * 10000)}`;
      const updated = await api.wallets.deposit(amountNum, key);
      setWallet(updated);
      setMessage(`Deposited ₹${amountNum.toLocaleString('en-IN')} into your available wallet balance.`);
    } catch (err) {
      setErrorMsg(err.message || 'Deposit failed');
    } finally {
      setIsDepositing(false);
    }
  };

  const handleConfirmDelivery = async (auctionId) => {
    setConfirmingAuctionId(auctionId);
    setErrorMsg(null);
    setMessage(null);
    try {
      await api.wallets.confirmDelivery(auctionId);
      setMessage(`Delivery confirmed for Auction #${auctionId}. Full settlement released to seller.`);
      await loadWallet();
    } catch (err) {
      setErrorMsg(err.message || 'Failed to confirm delivery');
    } finally {
      setConfirmingAuctionId(null);
    }
  };

  return (
    <div className="fixed inset-0 z-50 bg-black/75 backdrop-blur-sm flex items-center justify-center p-4 overflow-y-auto">
      <div className="bg-white dark:bg-zinc-950 border border-zinc-200 dark:border-zinc-800 w-full max-w-3xl shadow-2xl relative p-8 my-8 max-h-[90vh] flex flex-col">
        <div className="flex items-center justify-between border-b border-zinc-200 dark:border-zinc-800 pb-4 mb-6 shrink-0">
          <div className="flex items-center gap-2.5">
            <Wallet className="w-5 h-5 text-zinc-900 dark:text-white" />
            <div>
              <h3 className="font-bold text-sm uppercase tracking-wider text-zinc-900 dark:text-white">
                Escrow Wallet &amp; Audit Ledger
              </h3>
              <p className="text-[11px] font-mono text-zinc-400">
                Wallet Service (:8085) · Participation Deposits, Auto-Refunds &amp; Settlements
              </p>
            </div>
          </div>
          <div className="flex items-center gap-2">
            <button
              onClick={loadWallet}
              className="p-1.5 hover:bg-zinc-100 dark:hover:bg-zinc-900 text-zinc-500"
              title="Refresh Wallet"
            >
              <RefreshCw className={`w-4 h-4 ${isLoading ? 'animate-spin' : ''}`} />
            </button>
            <button onClick={onClose} className="p-1 hover:bg-zinc-100 dark:hover:bg-zinc-900 text-zinc-500">
              <X className="w-5 h-5" />
            </button>
          </div>
        </div>

        <div className="overflow-y-auto space-y-6 flex-1 pr-1">
          {message && (
            <div className="p-3 bg-emerald-50 dark:bg-emerald-950/40 border border-emerald-300 dark:border-emerald-800 text-xs text-emerald-800 dark:text-emerald-200 flex items-center gap-2">
              <CheckCircle2 className="w-4 h-4 text-emerald-600 shrink-0" />
              <span>{message}</span>
            </div>
          )}
          {errorMsg && (
            <div className="p-3 bg-rose-50 dark:bg-rose-950/40 border border-rose-300 dark:border-rose-800 text-xs text-rose-800 dark:text-rose-200 flex items-center gap-2">
              <AlertCircle className="w-4 h-4 text-rose-600 shrink-0" />
              <span>{errorMsg}</span>
            </div>
          )}

          {isLoading && !wallet ? (
            <div className="py-12 text-center text-xs font-mono text-zinc-400 animate-pulse">
              Loading wallet ledger...
            </div>
          ) : wallet ? (
            <>
              {/* Balances + Deposit Form */}
              <div className="grid grid-cols-1 md:grid-cols-3 gap-4 font-mono">
                <div className="p-4 border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900/50">
                  <span className="text-[10px] uppercase text-zinc-400 block mb-1">Available Balance</span>
                  <span className="text-2xl font-black text-emerald-600 dark:text-emerald-400 tabular-nums">
                    ₹ {Number(wallet.availableBalance || 0).toLocaleString('en-IN')}
                  </span>
                </div>
                <div className="p-4 border border-zinc-200 dark:border-zinc-800 bg-zinc-50 dark:bg-zinc-900/50">
                  <span className="text-[10px] uppercase text-zinc-400 block mb-1 flex items-center gap-1">
                    <Lock className="w-3 h-3" /> Locked in Escrow
                  </span>
                  <span className="text-2xl font-black text-amber-600 dark:text-amber-400 tabular-nums">
                    ₹ {Number(wallet.lockedBalance || 0).toLocaleString('en-IN')}
                  </span>
                </div>
                <form onSubmit={handleDeposit} className="p-4 border border-zinc-200 dark:border-zinc-800 bg-white dark:bg-zinc-950 flex flex-col justify-between gap-2">
                  <span className="text-[10px] uppercase text-zinc-400">Top Up Wallet (INR)</span>
                  <div className="flex gap-2">
                    <input
                      type="number"
                      min="100"
                      step="100"
                      value={depositAmount}
                      onChange={(e) => setDepositAmount(e.target.value)}
                      className="w-full px-2.5 py-1.5 text-xs border border-zinc-300 dark:border-zinc-700 bg-white dark:bg-zinc-900 text-zinc-900 dark:text-white"
                    />
                    <button
                      disabled={isDepositing}
                      type="submit"
                      className="px-3 py-1.5 bg-zinc-950 text-white dark:bg-white dark:text-zinc-950 text-xs font-bold flex items-center gap-1 shrink-0 hover:opacity-90 disabled:opacity-50"
                    >
                      <Plus className="w-3.5 h-3.5" />
                      <span>Add</span>
                    </button>
                  </div>
                </form>
              </div>

              {/* Active Settlements */}
              {wallet.settlements?.length > 0 && (
                <div>
                  <h4 className="text-[11px] font-mono uppercase tracking-widest text-zinc-400 mb-2">
                    Auction Settlements &amp; Delivery Confirmation ({wallet.settlements.length})
                  </h4>
                  <div className="space-y-2 text-xs font-mono">
                    {wallet.settlements.map((s) => (
                      <div
                        key={s.settlementId}
                        className="p-3 border border-zinc-200 dark:border-zinc-800 bg-zinc-50/70 dark:bg-zinc-900/40 flex flex-col sm:flex-row sm:items-center justify-between gap-3"
                      >
                        <div>
                          <div className="font-bold text-zinc-900 dark:text-white">
                            Auction #{s.auctionId} · {s.status}
                          </div>
                          <div className="text-[11px] text-zinc-500 mt-0.5">
                            Gross: ₹{Number(s.grossAmount).toLocaleString('en-IN')} · Escrow Adjusted: ₹{Number(s.escrowAppliedAmount).toLocaleString('en-IN')} · Net Paid: ₹{Number(s.netPayableAmount).toLocaleString('en-IN')}
                          </div>
                        </div>
                        {s.status === 'AWAITING_DELIVERY_CONFIRMATION' && s.winnerId === wallet.userId && (
                          <button
                            disabled={confirmingAuctionId === s.auctionId}
                            onClick={() => handleConfirmDelivery(s.auctionId)}
                            className="px-3 py-1.5 bg-emerald-600 text-white font-bold text-[11px] hover:bg-emerald-500 transition disabled:opacity-50 shrink-0"
                          >
                            {confirmingAuctionId === s.auctionId ? 'Releasing...' : 'Confirm Delivery & Release'}
                          </button>
                        )}
                      </div>
                    ))}
                  </div>
                </div>
              )}

              {/* Escrow Locks */}
              <div>
                <h4 className="text-[11px] font-mono uppercase tracking-widest text-zinc-400 mb-2">
                  Participation Escrow Locks ({wallet.escrowLocks?.length || 0})
                </h4>
                {(!wallet.escrowLocks || wallet.escrowLocks.length === 0) ? (
                  <p className="text-xs font-mono text-zinc-400 p-3 border border-zinc-200 dark:border-zinc-800">
                    No escrow locks yet. Lock a refundable participation deposit inside any active lot before bidding.
                  </p>
                ) : (
                  <div className="space-y-1.5 text-xs font-mono">
                    {wallet.escrowLocks.map((lock) => (
                      <div key={lock.lockId} className="p-2.5 border border-zinc-200 dark:border-zinc-800 flex items-center justify-between">
                        <span>Auction #{lock.auctionId}</span>
                        <div className="flex items-center gap-3">
                          <span className="font-bold">₹{Number(lock.amount).toLocaleString('en-IN')}</span>
                          <span className={`px-2 py-0.5 text-[10px] font-bold ${
                            lock.status === 'REFUNDED'
                              ? 'bg-emerald-50 text-emerald-700 dark:bg-emerald-950/60 dark:text-emerald-300'
                              : lock.status === 'LOCKED'
                              ? 'bg-amber-50 text-amber-700 dark:bg-amber-950/60 dark:text-amber-300'
                              : 'bg-zinc-100 text-zinc-700 dark:bg-zinc-800 dark:text-zinc-300'
                          }`}>
                            {lock.status}
                          </span>
                        </div>
                      </div>
                    ))}
                  </div>
                )}
              </div>

              {/* Audit Transaction Ledger */}
              <div>
                <h4 className="text-[11px] font-mono uppercase tracking-widest text-zinc-400 mb-2">
                  Auditable Transaction Ledger ({wallet.transactions?.length || 0})
                </h4>
                {(!wallet.transactions || wallet.transactions.length === 0) ? (
                  <p className="text-xs font-mono text-zinc-400 p-3 border border-zinc-200 dark:border-zinc-800">
                    No transactions recorded yet.
                  </p>
                ) : (
                  <div className="max-h-52 overflow-y-auto space-y-1.5 text-xs font-mono">
                    {wallet.transactions.map((tx) => {
                      const isCredit = tx.type === 'DEPOSIT' || tx.type === 'ESCROW_REFUND' || tx.type === 'SELLER_PAYOUT';
                      return (
                        <div key={tx.txId} className="p-2.5 border border-zinc-200/70 dark:border-zinc-800/70 flex items-center justify-between gap-3">
                          <div className="flex items-center gap-2 min-w-0">
                            {isCredit ? (
                              <ArrowDownLeft className="w-3.5 h-3.5 text-emerald-500 shrink-0" />
                            ) : (
                              <ArrowUpRight className="w-3.5 h-3.5 text-amber-500 shrink-0" />
                            )}
                            <div className="truncate">
                              <span className="font-bold text-zinc-900 dark:text-white mr-2">{tx.type}</span>
                              <span className="text-zinc-500">{tx.description}</span>
                            </div>
                          </div>
                          <div className="text-right shrink-0">
                            <span className={`font-bold ${isCredit ? 'text-emerald-600 dark:text-emerald-400' : 'text-zinc-900 dark:text-white'}`}>
                              {isCredit ? '+' : '-'}₹{Number(tx.amount).toLocaleString('en-IN')}
                            </span>
                            <span className="block text-[10px] text-zinc-400">
                              Bal: ₹{Number(tx.balanceAfter).toLocaleString('en-IN')}
                            </span>
                          </div>
                        </div>
                      );
                    })}
                  </div>
                )}
              </div>
            </>
          ) : null}
        </div>
      </div>
    </div>
  );
};
