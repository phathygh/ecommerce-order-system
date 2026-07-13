// Update these for Kubernetes (NodePort / LoadBalancer IP + port)
const PRODUCT_API = "http://localhost:8081";
const ORDER_API = "http://localhost:8082";

async function loadProducts() {
    const container = document.getElementById("products");
    container.innerHTML = "Loading...";
    try {
        const res = await fetch(`${PRODUCT_API}/products`);
        const products = await res.json();
        container.innerHTML = "";
        products.forEach(p => {
            const card = document.createElement("div");
            card.className = "card";
            renderView(card, p);
            container.appendChild(card);
        });
    } catch (e) {
        container.innerHTML = `<p class="error">Failed to load products: ${e.message}</p>`;
    }
}

function escapeHtml(s) {
    return String(s ?? "").replace(/[&<>"']/g, c =>
        ({ "&": "&amp;", "<": "&lt;", ">": "&gt;", '"': "&quot;", "'": "&#39;" }[c]));
}

function renderView(card, p) {
    card.innerHTML = `
        <h3>${escapeHtml(p.name)}</h3>
        <p>${escapeHtml(p.description || "")}</p>
        <p><strong>$${p.price}</strong></p>
        <p>Stock: ${p.stock}</p>
        <div class="card-actions">
            <button class="buy-btn">Buy</button>
            <button class="edit-btn">Edit</button>
            <button class="delete-btn">Delete</button>
        </div>
    `;
    card.querySelector(".buy-btn").addEventListener("click", () => buy(p.id));
    card.querySelector(".edit-btn").addEventListener("click", () => renderEdit(card, p));
    card.querySelector(".delete-btn").addEventListener("click", () => deleteProduct(p.id));
}

function renderEdit(card, p) {
    card.innerHTML = `
        <input class="e-name" type="text" value="${escapeHtml(p.name)}" placeholder="Name">
        <input class="e-desc" type="text" value="${escapeHtml(p.description || "")}" placeholder="Description">
        <input class="e-price" type="number" step="0.01" min="0" value="${p.price}" placeholder="Price">
        <input class="e-stock" type="number" min="0" value="${p.stock}" placeholder="Stock">
        <div class="card-actions">
            <button class="save-btn">Save</button>
            <button class="cancel-btn">Cancel</button>
        </div>
    `;
    card.querySelector(".save-btn").addEventListener("click", () => saveEdit(card, p.id));
    card.querySelector(".cancel-btn").addEventListener("click", () => renderView(card, p));
}

async function saveEdit(card, id) {
    const updated = {
        name: card.querySelector(".e-name").value,
        description: card.querySelector(".e-desc").value,
        price: parseFloat(card.querySelector(".e-price").value),
        stock: parseInt(card.querySelector(".e-stock").value, 10)
    };
    try {
        const res = await fetch(`${PRODUCT_API}/products/${id}`, {
            method: "PUT",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(updated)
        });
        const saved = await res.json();
        renderView(card, saved);
    } catch (e) {
        alert("Update failed: " + e.message);
    }
}

async function buy(id) {
    try {
        await fetch(`${PRODUCT_API}/products/${id}/buy?quantity=1`, { method: "POST" });
        alert("Purchase requested! Refresh orders in a moment.");
        setTimeout(() => { loadOrders(); loadProducts(); }, 1500);
    } catch (e) {
        alert("Buy failed: " + e.message);
    }
}

async function deleteProduct(id) {
    if (!confirm("Delete this product?")) return;
    try {
        await fetch(`${PRODUCT_API}/products/${id}`, { method: "DELETE" });
        loadProducts();
    } catch (e) {
        alert("Delete failed: " + e.message);
    }
}

async function createProduct(event) {
    event.preventDefault();
    const product = {
        name: document.getElementById("p-name").value,
        description: document.getElementById("p-desc").value,
        price: parseFloat(document.getElementById("p-price").value),
        stock: parseInt(document.getElementById("p-stock").value, 10)
    };
    try {
        await fetch(`${PRODUCT_API}/products`, {
            method: "POST",
            headers: { "Content-Type": "application/json" },
            body: JSON.stringify(product)
        });
        document.getElementById("product-form").reset();
        loadProducts();
    } catch (e) {
        alert("Create failed: " + e.message);
    }
}

async function loadOrders() {
    const tbody = document.querySelector("#orders tbody");
    tbody.innerHTML = "";
    try {
        const res = await fetch(`${ORDER_API}/orders`);
        const orders = await res.json();
        orders.forEach(o => {
            const tr = document.createElement("tr");
            tr.innerHTML = `<td>${o.id}</td><td>${o.productId}</td><td>${o.quantity}</td><td>${o.status}</td><td>${o.createdAt || ""}</td>`;
            tbody.appendChild(tr);
        });
    } catch (e) {
        tbody.innerHTML = `<tr><td colspan="5" class="error">Failed to load orders: ${e.message}</td></tr>`;
    }
}

document.getElementById("product-form").addEventListener("submit", createProduct);
document.getElementById("refresh-orders").addEventListener("click", loadOrders);

loadProducts();
loadOrders();
