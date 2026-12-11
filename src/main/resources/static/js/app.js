// Front end for the Library API. Plain JavaScript: no frameworks.
// Every action calls our REST API with fetch() and redraws a table.

const API = '/api';
let bookPage = 0;
let bookSearch = '';

// ---------- helpers ----------

/** Call the API. Returns the JSON body, or throws an Error with the API's message. */
async function api(path, options = {}) {
    const response = await fetch(API + path, {
        headers: { 'Content-Type': 'application/json' },
        ...options,
    });
    if (response.status === 204) return null;          // e.g. after DELETE
    const body = await response.json();
    if (!response.ok) {
        // Our GlobalExceptionHandler always sends { message, fieldErrors? }
        const details = body.fieldErrors ? ': ' + Object.values(body.fieldErrors).join(', ') : '';
        throw new Error(body.message + details);
    }
    return body;
}

/** Escape text before putting it in HTML, so user input can't inject scripts (XSS). */
function esc(value) {
    return String(value ?? '').replace(/[&<>"']/g, c =>
        ({ '&': '&amp;', '<': '&lt;', '>': '&gt;', '"': '&quot;', "'": '&#39;' }[c]));
}

function showMessage(text, type = 'success') {
    const box = document.getElementById('message');
    box.textContent = text;
    box.className = 'message ' + type;
    clearTimeout(showMessage.timer);
    showMessage.timer = setTimeout(() => box.classList.add('hidden'), 5000);
}

/** Turn a form into an object; empty fields become null. */
function formData(form) {
    const data = {};
    new FormData(form).forEach((value, key) => {
        data[key] = value === '' ? null : value;
    });
    return data;
}

function emptyRow(cols, text) {
    return `<tr><td colspan="${cols}" class="empty">${text}</td></tr>`;
}

// ---------- tabs ----------

document.querySelectorAll('.tab').forEach(tab => {
    tab.addEventListener('click', () => {
        document.querySelectorAll('.tab').forEach(t => t.classList.remove('active'));
        document.querySelectorAll('.panel').forEach(p => p.classList.add('hidden'));
        tab.classList.add('active');
        document.getElementById(tab.dataset.tab).classList.remove('hidden');
        if (tab.dataset.tab === 'books') loadBooks();
        if (tab.dataset.tab === 'members') loadMembers();
        if (tab.dataset.tab === 'loans') loadLoansTab();
    });
});

// ---------- books ----------

async function loadBooks() {
    const query = `?page=${bookPage}&size=5&sort=title` + (bookSearch ? `&search=${encodeURIComponent(bookSearch)}` : '');
    const data = await api('/books' + query);
    const rows = data.content.map(b => `
        <tr>
            <td>${b.id}</td>
            <td><strong>${esc(b.title)}</strong></td>
            <td>${esc(b.author)}</td>
            <td>${esc(b.isbn)}</td>
            <td>${esc(b.publishedYear)}</td>
            <td><span class="badge ${b.availableCopies > 0 ? 'ok' : 'none'}">${b.availableCopies} / ${b.totalCopies}</span></td>
            <td><button class="small danger" onclick="deleteBook(${b.id})">Delete</button></td>
        </tr>`).join('');
    document.getElementById('book-rows').innerHTML = rows || emptyRow(7, 'No books found');

    const { number, totalPages } = data.page;
    document.getElementById('page-info').textContent = `Page ${number + 1} of ${Math.max(totalPages, 1)}`;
    document.getElementById('prev-page').disabled = number === 0;
    document.getElementById('next-page').disabled = number + 1 >= totalPages;
}

document.getElementById('book-form').addEventListener('submit', async e => {
    e.preventDefault();
    try {
        const data = formData(e.target);
        data.publishedYear = data.publishedYear && Number(data.publishedYear);
        data.totalCopies = Number(data.totalCopies);
        const book = await api('/books', { method: 'POST', body: JSON.stringify(data) });
        showMessage(`Added "${book.title}"`);
        e.target.reset();
        loadBooks();
    } catch (err) {
        showMessage(err.message, 'error');
    }
});

async function deleteBook(id) {
    try {
        await api(`/books/${id}`, { method: 'DELETE' });
        showMessage('Book deleted');
        loadBooks();
    } catch (err) {
        showMessage(err.message, 'error');
    }
}

document.getElementById('search-form').addEventListener('submit', e => {
    e.preventDefault();
    bookSearch = e.target.search.value.trim();
    bookPage = 0;
    loadBooks();
});
document.getElementById('prev-page').addEventListener('click', () => { bookPage--; loadBooks(); });
document.getElementById('next-page').addEventListener('click', () => { bookPage++; loadBooks(); });

// ---------- members ----------

async function loadMembers() {
    const members = await api('/members');
    document.getElementById('member-rows').innerHTML = members.map(m => `
        <tr>
            <td>${m.id}</td>
            <td><strong>${esc(m.name)}</strong></td>
            <td>${esc(m.email)}</td>
            <td>${esc(m.phone)}</td>
            <td>${esc(m.joinedDate)}</td>
            <td><button class="small danger" onclick="deleteMember(${m.id})">Delete</button></td>
        </tr>`).join('') || emptyRow(6, 'No members yet');
}

document.getElementById('member-form').addEventListener('submit', async e => {
    e.preventDefault();
    try {
        const member = await api('/members', { method: 'POST', body: JSON.stringify(formData(e.target)) });
        showMessage(`Added member ${member.name}`);
        e.target.reset();
        loadMembers();
    } catch (err) {
        showMessage(err.message, 'error');
    }
});

async function deleteMember(id) {
    try {
        await api(`/members/${id}`, { method: 'DELETE' });
        showMessage('Member deleted');
        loadMembers();
    } catch (err) {
        showMessage(err.message, 'error');
    }
}

// ---------- loans ----------

async function loadLoansTab() {
    const [members, books] = await Promise.all([api('/members'), api('/books?size=100&sort=title')]);
    const memberOptions = members.map(m => `<option value="${m.id}">${esc(m.name)}</option>`).join('');
    document.getElementById('borrow-member').innerHTML = memberOptions;
    document.getElementById('borrow-book').innerHTML = books.content.map(b =>
        `<option value="${b.id}">${esc(b.title)} (${b.availableCopies} available)</option>`).join('');

    const history = document.getElementById('history-member');
    const selected = history.value;
    history.innerHTML = memberOptions;
    if (selected) history.value = selected;
    loadMemberLoans();
    loadOverdue();
}

async function loadMemberLoans() {
    const memberId = document.getElementById('history-member').value;
    if (!memberId) {
        document.getElementById('loan-rows').innerHTML = emptyRow(8, 'Add a member first');
        return;
    }
    const loans = await api(`/members/${memberId}/loans`);
    document.getElementById('loan-rows').innerHTML = loans.map(l => `
        <tr>
            <td>#${l.id}</td>
            <td>${esc(l.bookTitle)}</td>
            <td>${l.borrowDate}</td>
            <td>${l.dueDate}</td>
            <td>${l.returnDate ?? '—'}</td>
            <td>${l.fine}</td>
            <td><span class="badge ${l.status === 'BORROWED' ? 'out' : 'back'}">${l.status}</span></td>
            <td>${l.status === 'BORROWED' ? `<button class="small" onclick="returnLoan(${l.id})">Return</button>` : ''}</td>
        </tr>`).join('') || emptyRow(8, 'No loans for this member');
}

async function loadOverdue() {
    const loans = await api('/loans/overdue');
    document.getElementById('overdue-rows').innerHTML = loans.map(l => `
        <tr><td>#${l.id}</td><td>${esc(l.bookTitle)}</td><td>${esc(l.memberName)}</td><td>${l.dueDate}</td></tr>`).join('')
        || emptyRow(4, 'Nothing overdue 🎉');
}

document.getElementById('history-member').addEventListener('change', loadMemberLoans);

document.getElementById('borrow-form').addEventListener('submit', async e => {
    e.preventDefault();
    try {
        const data = formData(e.target);
        const loan = await api('/loans/borrow', {
            method: 'POST',
            body: JSON.stringify({ memberId: Number(data.memberId), bookId: Number(data.bookId) }),
        });
        showMessage(`${loan.memberName} borrowed "${loan.bookTitle}". Due on ${loan.dueDate}.`);
        document.getElementById('history-member').value = loan.memberId;
        loadLoansTab();
    } catch (err) {
        showMessage(err.message, 'error');
    }
});

async function returnLoan(id) {
    try {
        const loan = await api(`/loans/${id}/return`, { method: 'POST' });
        showMessage(loan.fine > 0
            ? `Returned late. Fine: ₹${loan.fine}`
            : `"${loan.bookTitle}" returned on time. No fine.`);
        loadLoansTab();
    } catch (err) {
        showMessage(err.message, 'error');
    }
}

// first screen
loadBooks().catch(err => showMessage('Could not reach the API: ' + err.message, 'error'));
