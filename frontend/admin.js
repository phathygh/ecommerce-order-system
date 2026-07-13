// Update this for Kubernetes (NodePort / LoadBalancer IP + port)
const ORDER_API = "http://localhost:8082";

async function loadOrders() {
    const tbody = document.querySelector("#orders tbody");
    const pendingOnly = document.getElementById("pending-only").checked;
    tbody.innerHTML = "";
    try {
        const res = await fetch(`${ORDER_API}/orders`);
        let orders = await res.json();
        orders.sort((a, b) => b.id - a.id);
        if (pendingOnly) orders = orders.filter(o => o.status === "PENDING");

        if (orders.length === 0) {
            tbody.innerHTML = `<tr><td colspan="6">No orders.</td></tr>`;
            return;
        }

        orders.forEach(o => {
            const tr = document.createElement("tr");
            const isPending = o.status === "PENDING";
            tr.innerHTML = `
                <td>${o.id}</td>
                <td>${o.productId}</td>
                <td>${o.quantity}</td>
                <td><span class="status status-${o.status.toLowerCase()}">${o.status}</span></td>
                <td>${o.createdAt || ""}</td>
                <td></td>
            `;
            const actionCell = tr.lastElementChild;
            if (isPending) {
                const btn = document.createElement("button");
                btn.textContent = "Confirm";
                btn.className = "confirm-btn";
                btn.addEventListener("click", () => confirmOrder(o.id, btn));
                actionCell.appendChild(btn);
            } else {
                actionCell.textContent = "—";
            }
            tbody.appendChild(tr);
        });
    } catch (e) {
        tbody.innerHTML = `<tr><td colspan="6" class="error">Failed to load orders: ${e.message}</td></tr>`;
    }
}

async function confirmOrder(id, btn) {
    btn.disabled = true;
    btn.textContent = "Confirming...";
    try {
        await fetch(`${ORDER_API}/orders/${id}/complete`, { method: "POST" });
        // completion is async (goes through RabbitMQ); poll until status flips
        for (let i = 0; i < 10; i++) {
            await new Promise(r => setTimeout(r, 800));
            const res = await fetch(`${ORDER_API}/orders/${id}`);
            const order = await res.json();
            if (order.status === "COMPLETED") break;
        }
        loadOrders();
    } catch (e) {
        alert("Confirm failed: " + e.message);
        btn.disabled = false;
        btn.textContent = "Confirm";
    }
}

document.getElementById("refresh").addEventListener("click", loadOrders);
document.getElementById("pending-only").addEventListener("change", loadOrders);

loadOrders();
