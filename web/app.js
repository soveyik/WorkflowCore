document.addEventListener('DOMContentLoaded', () => {

    const btnSuccess = document.getElementById('btn-success');
    const btnFailure = document.getElementById('btn-failure');
    const btnClearLogs = document.getElementById('btn-clear-logs');
    const speedSelect = document.getElementById('simulation-speed');

    const stateBadge = document.getElementById('workflow-state-badge');
    const sagaStackContainer = document.getElementById('saga-stack');
    const stackCountBadge = document.getElementById('stack-count');
    const logConsole = document.getElementById('log-console');

    // Context Table Value Rows
    const ctxBalance = document.getElementById('ctx-balance');
    const ctxStock = document.getElementById('ctx-stock');
    const ctxInvoice = document.getElementById('ctx-invoice');
    const ctxNotif = document.getElementById('ctx-notif');
    const ctxTracking = document.getElementById('ctx-tracking');

    let completedStack = [];

    btnSuccess.addEventListener('click', () => runSimulation('success'));
    btnFailure.addEventListener('click', () => runSimulation('failure'));
    btnClearLogs.addEventListener('click', clearLogs);

    function clearLogs() {
        logConsole.innerHTML = '<div class="log-row sys">[INIT] Console cleared. Ready for next run.</div>';
    }

    function addLog(message, type = 'info') {
        const time = new Date().toLocaleTimeString('en-US', { hour12: false });
        const line = document.createElement('div');
        line.className = `log-row ${type}`;
        line.textContent = `[${time}] ${message}`;
        logConsole.appendChild(line);
        logConsole.scrollTop = logConsole.scrollHeight;
    }

    function setWorkflowState(state) {
        stateBadge.textContent = `State: ${state}`;
        stateBadge.className = `state-pill state-${state.toLowerCase()}`;
    }

    function resetNodes() {
        const stepCards = document.querySelectorAll('.step-card, .sub-step-card');
        stepCards.forEach(card => {
            const isSub = card.classList.contains('sub-step-card');
            const isParallel = card.classList.contains('parallel-card');
            card.className = isSub ? 'sub-step-card pending' : isParallel ? 'step-card parallel-card pending' : 'step-card pending';
            
            const pill = card.querySelector('.step-status-pill');
            if (pill) pill.textContent = 'Pending';
        });

        completedStack = [];
        updateStackUI();

        // Reset Context Table Values
        ctxBalance.textContent = '$500.00';
        ctxStock.textContent = '10 units';
        ctxInvoice.textContent = 'N/A';
        ctxInvoice.className = 'key-val muted';
        ctxNotif.textContent = 'N/A';
        ctxNotif.className = 'key-val muted';
        ctxTracking.textContent = 'N/A';
        ctxTracking.className = 'key-val muted';
    }

    function updateStackUI() {
        stackCountBadge.textContent = `${completedStack.length} items`;
        if (completedStack.length === 0) {
            sagaStackContainer.innerHTML = '<div class="stack-empty">Stack is empty. Completed steps will be pushed here.</div>';
            return;
        }

        sagaStackContainer.innerHTML = '';
        for (let i = completedStack.length - 1; i >= 0; i--) {
            const stepName = completedStack[i];
            const item = document.createElement('div');
            item.className = 'stack-item';
            item.innerHTML = `<span class="stack-item-name">${stepName}</span> <span class="stack-item-depth">#${i + 1}</span>`;
            sagaStackContainer.appendChild(item);
        }
    }

    function setNodeStatus(nodeId, status) {
        const el = document.getElementById(`node-${nodeId}`);
        if (!el) return;

        const isSub = el.classList.contains('sub-step-card');
        const isParallel = el.classList.contains('parallel-card');

        el.className = isSub ? `sub-step-card ${status.toLowerCase()}` :
                       isParallel ? `step-card parallel-card ${status.toLowerCase()}` : `step-card ${status.toLowerCase()}`;

        const pill = el.querySelector('.step-status-pill');
        if (pill) {
            pill.textContent = status.charAt(0).toUpperCase() + status.slice(1);
        }
    }

    const sleep = (ms) => new Promise(resolve => setTimeout(resolve, ms));

    async function runSimulation(type) {
        btnSuccess.disabled = true;
        btnFailure.disabled = true;

        const speed = parseInt(speedSelect.value, 10) || 1000;
        resetNodes();

        addLog(`Executing workflow pipeline scenario: '${type.toUpperCase()}'`, 'info');
        setWorkflowState('RUNNING');

        // Step 1: PaymentStep
        addLog('Executing Step 01: [PaymentStep]...', 'info');
        setNodeStatus('PaymentStep', 'running');
        await sleep(speed);

        ctxBalance.textContent = '$350.00';
        setNodeStatus('PaymentStep', 'completed');
        completedStack.push('PaymentStep');
        updateStackUI();
        addLog('Step 01 [PaymentStep] completed. Balance updated: $350.00 (charged $150.00)', 'success');

        // Step 2: InventoryStep
        addLog('Executing Step 02: [InventoryStep]...', 'info');
        setNodeStatus('InventoryStep', 'running');
        await sleep(speed);

        ctxStock.textContent = '9 units';
        setNodeStatus('InventoryStep', 'completed');
        completedStack.push('InventoryStep');
        updateStackUI();
        addLog('Step 02 [InventoryStep] completed. Reserved 1x LAPTOP-PRO-15 (Remaining stock: 9)', 'success');

        // Step 3: Parallel Group
        addLog('Executing Step 03: [Parallel-Billing-Notification] branches in parallel...', 'info');
        setNodeStatus('Parallel-Billing-Notification', 'running');
        setNodeStatus('InvoiceStep', 'running');
        setNodeStatus('NotificationStep', 'running');
        await sleep(speed);

        ctxInvoice.textContent = 'ISSUED (#INV-90210)';
        ctxInvoice.className = 'key-val';
        setNodeStatus('InvoiceStep', 'completed');

        const recipient = type === 'success' ? 'alice@example.com' : 'bob@example.com';
        ctxNotif.textContent = `DELIVERED (${recipient})`;
        ctxNotif.className = 'key-val';
        setNodeStatus('NotificationStep', 'completed');

        setNodeStatus('Parallel-Billing-Notification', 'completed');
        completedStack.push('Parallel-Billing-Notification');
        updateStackUI();
        addLog(`Step 03 [Parallel Group] completed. Generated invoice #INV-90210 & dispatched notification to ${recipient}`, 'success');

        // Step 4: ShippingStep
        addLog('Executing Step 04: [ShippingStep]...', 'info');
        setNodeStatus('ShippingStep', 'running');
        await sleep(speed);

        if (type === 'success') {
            ctxTracking.textContent = 'DISPATCHED (TRK-771920-US)';
            ctxTracking.className = 'key-val';
            setNodeStatus('ShippingStep', 'completed');
            addLog('Step 04 [ShippingStep] completed. Dispatch tracking ID: TRK-771920-US', 'success');
            setWorkflowState('COMPLETED');
            addLog('Workflow pipeline completed successfully.', 'success');

            fetch('/api/execute', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ type: 'success' })
            }).catch(err => console.log("Backend sync:", err));

        } else {
            // Failure Simulation
            setNodeStatus('ShippingStep', 'failed');
            addLog('Step 04 [ShippingStep] FAILED: Courier API returned 503 Service Unavailable.', 'error');
            await sleep(speed * 0.7);

            // Saga Rollback
            setWorkflowState('COMPENSATING');
            addLog('Triggering Saga Rollback Compensation mechanism (LIFO Stack Order)...', 'rollback');
            await sleep(speed * 0.7);

            // Rollback 1: Parallel Group
            const item1 = completedStack.pop();
            updateStackUI();
            addLog(`[Saga Rollback] Compensating step [${item1}]...`, 'rollback');
            setNodeStatus('Parallel-Billing-Notification', 'compensating');
            setNodeStatus('NotificationStep', 'compensating');
            setNodeStatus('InvoiceStep', 'compensating');
            await sleep(speed);

            ctxNotif.textContent = 'CANCELLATION_NOTICE_SENT';
            ctxNotif.className = 'key-val muted';
            ctxInvoice.textContent = 'CANCELLED/VOID';
            ctxInvoice.className = 'key-val muted';
            addLog(`Sent cancellation notice email/SMS to ${recipient}`, 'warn');
            addLog(`Voided invoice #INV-90210 in accounting ledger`, 'warn');

            // Rollback 2: InventoryStep
            const item2 = completedStack.pop();
            updateStackUI();
            addLog(`[Saga Rollback] Compensating step [${item2}]...`, 'rollback');
            setNodeStatus('InventoryStep', 'compensating');
            await sleep(speed);

            ctxStock.textContent = '10 units';
            addLog(`Restored 1x LAPTOP-PRO-15 back to warehouse stock (Stock: 10)`, 'warn');

            // Rollback 3: PaymentStep
            const item3 = completedStack.pop();
            updateStackUI();
            addLog(`[Saga Rollback] Compensating step [${item3}]...`, 'rollback');
            setNodeStatus('PaymentStep', 'compensating');
            await sleep(speed);

            ctxBalance.textContent = '$500.00';
            addLog(`Refunded $150.00 payment. Restored balance to $500.00`, 'warn');

            setWorkflowState('FAILED');
            addLog('Saga Compensation Complete. All changes reverted. Final Workflow State: FAILED', 'error');

            fetch('/api/execute', {
                method: 'POST',
                headers: { 'Content-Type': 'application/json' },
                body: JSON.stringify({ type: 'failure' })
            }).catch(err => console.log("Backend sync:", err));
        }

        btnSuccess.disabled = false;
        btnFailure.disabled = false;
    }
});
