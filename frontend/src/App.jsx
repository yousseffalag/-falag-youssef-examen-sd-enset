import { useEffect, useState } from 'react';

async function api(path, options = {}) {
  const response = await fetch(path, {
    ...options,
    headers: { 'Content-Type': 'application/json', ...options.headers },
  });
  const text = await response.text();
  if (!response.ok) throw new Error(text || `Erreur HTTP ${response.status}`);
  if (!text) return null;
  try {
    return JSON.parse(text);
  } catch {
    return text;
  }
}

function ErrorMessage({ children }) {
  return children ? <p className="message" role="alert">{children}</p> : null;
}

export default function App() {
  const [beneficiaries, setBeneficiaries] = useState([]);
  const [transfers, setTransfers] = useState([]);
  const [beneficiaryError, setBeneficiaryError] = useState('');
  const [transferError, setTransferError] = useState('');
  const [beneficiaryMessage, setBeneficiaryMessage] = useState('');
  const [transferMessage, setTransferMessage] = useState('');
  const [chatMessage, setChatMessage] = useState('');
  const [chatHistory, setChatHistory] = useState([]);
  const [chatError, setChatError] = useState('');
  const [busy, setBusy] = useState(false);

  async function loadBeneficiaries() {
    setBeneficiaryError('');
    try {
      setBeneficiaries(await api('/api/beneficiaries/queries/all'));
    } catch (error) {
      setBeneficiaryError(`Chargement impossible : ${error.message}`);
    }
  }

  async function loadTransfers() {
    setTransferError('');
    try {
      setTransfers(await api('/api/transfers/queries/all'));
    } catch (error) {
      setTransferError(`Chargement impossible : ${error.message}`);
    }
  }

  useEffect(() => {
    loadBeneficiaries();
    loadTransfers();
  }, []);

  async function createBeneficiary(event) {
    event.preventDefault();
    const formElement = event.currentTarget;
    setBeneficiaryError('');
    setBeneficiaryMessage('');
    setBusy(true);
    const form = new FormData(formElement);
    const request = Object.fromEntries(form.entries());
    try {
      const id = await api('/api/beneficiaries/commands/create', {
        method: 'POST',
        body: JSON.stringify(request),
      });
      setBeneficiaryMessage(`Bénéficiaire créé. Identifiant : ${id}`);
      formElement.reset();
      await loadBeneficiaries();
    } catch (error) {
      setBeneficiaryError(error.message);
    } finally {
      setBusy(false);
    }
  }

  async function createTransfer(event) {
    event.preventDefault();
    const formElement = event.currentTarget;
    setTransferError('');
    setTransferMessage('');
    setBusy(true);
    const form = new FormData(formElement);
    const values = Object.fromEntries(form.entries());
    const request = {
      ...values,
      montant: Number(values.montant),
    };
    try {
      const id = await api('/api/transfers/commands/create', {
        method: 'POST',
        body: JSON.stringify(request),
      });
      setTransferMessage(`Virement créé. Identifiant : ${id}`);
      formElement.reset();
      await loadTransfers();
    } catch (error) {
      setTransferError(error.message);
    } finally {
      setBusy(false);
    }
  }

  async function updateTransferStatus(id, status) {
    setTransferError('');
    setTransferMessage('');
    try {
      await api(`/api/transfers/commands/${encodeURIComponent(id)}/status`, {
        method: 'PUT',
        body: JSON.stringify({ status }),
      });
      setTransferMessage(`État du virement mis à jour : ${status}`);
      await loadTransfers();
    } catch (error) {
      setTransferError(error.message);
    }
  }

  async function sendChat(event) {
    event.preventDefault();
    const question = chatMessage.trim();
    if (!question) return;
    setChatError('');
    setChatHistory((history) => [...history, { role: 'Vous', text: question }]);
    setChatMessage('');
    try {
      const answer = await api('/api/chat', {
        method: 'POST',
        body: JSON.stringify({ message: question }),
      });
      setChatHistory((history) => [...history, { role: 'Assistant', text: answer.answer }]);
    } catch (error) {
      setChatError(error.message);
    }
  }

  return (
    <>
      <header className="site-header">
        <a className="brand" href="#top">Banque</a>
        <nav aria-label="Navigation principale">
          <a href="#beneficiaries">Bénéficiaires</a>
          <a href="#transfers">Virements</a>
          <a href="#assistant">Assistant</a>
        </nav>
      </header>
      <main className="page" id="top">
        <header className="page-header">
          <p className="eyebrow">Espace client</p>
          <h1>Services bancaires</h1>
          <p>Gérez vos bénéficiaires et vos virements.</p>
        </header>

      <section className="section" id="beneficiaries" aria-labelledby="beneficiaries-title">
        <div className="section-heading">
          <h2 id="beneficiaries-title">Bénéficiaires</h2>
          <button type="button" onClick={loadBeneficiaries}>Actualiser</button>
        </div>
        <form className="form-grid" onSubmit={createBeneficiary}>
          <label>Prénom<input name="prenom" required /></label>
          <label>Nom<input name="nom" required /></label>
          <label>RIB<input name="rib" inputMode="numeric" minLength="24" maxLength="24" required /></label>
          <label>Type de personne
            <select name="typePersonne" defaultValue="PHYSICAL">
              <option value="PHYSICAL">Personne physique</option>
              <option value="MORAL">Personne morale</option>
            </select>
          </label>
          <button type="submit" disabled={busy}>Créer le bénéficiaire</button>
        </form>
        <ErrorMessage>{beneficiaryError}</ErrorMessage>
        <p className="message" role="status">{beneficiaryMessage}</p>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Prénom</th><th>Nom</th><th>RIB</th><th>Type</th><th>Identifiant</th></tr></thead>
            <tbody>
              {beneficiaries.map((beneficiary) => (
                <tr key={beneficiary.beneficiaryId}>
                  <td>{beneficiary.prenom}</td><td>{beneficiary.nom}</td><td>{beneficiary.rib}</td>
                  <td>{beneficiary.typePersonne}</td><td>{beneficiary.beneficiaryId}</td>
                </tr>
              ))}
              {beneficiaries.length === 0 && <tr><td colSpan="5">Aucun bénéficiaire à afficher.</td></tr>}
            </tbody>
          </table>
        </div>
      </section>

      <section className="section" id="transfers" aria-labelledby="transfers-title">
        <div className="section-heading">
          <h2 id="transfers-title">Virements</h2>
          <button type="button" onClick={loadTransfers}>Actualiser</button>
        </div>
        <form className="form-grid" onSubmit={createTransfer}>
          <label>Bénéficiaire
            <select name="beneficiaryId" required defaultValue="">
              <option value="" disabled>Choisir un bénéficiaire</option>
              {beneficiaries.map((beneficiary) => (
                <option key={beneficiary.beneficiaryId} value={beneficiary.beneficiaryId}>
                  {beneficiary.prenom} {beneficiary.nom} — {beneficiary.beneficiaryId}
                </option>
              ))}
            </select>
          </label>
          <label>RIB du compte débité<input name="ribCompteDebite" inputMode="numeric" minLength="24" maxLength="24" required /></label>
          <label>Montant (DH)<input name="montant" type="number" min="100.01" step="0.01" required /></label>
          <label>Description<input name="description" required /></label>
          <label>Date<input name="date" type="date" defaultValue={new Date().toISOString().slice(0, 10)} required /></label>
          <label>Type
            <select name="type" defaultValue="NORMAL"><option value="NORMAL">Normal</option><option value="INSTANT">Instantané</option></select>
          </label>
          <button type="submit" disabled={busy || beneficiaries.length === 0}>Créer le virement</button>
        </form>
        <ErrorMessage>{transferError}</ErrorMessage>
        <p className="message" role="status">{transferMessage}</p>
        <div className="table-wrap">
          <table>
            <thead><tr><th>Date</th><th>Bénéficiaire</th><th>Montant</th><th>Description</th><th>Type</th><th>État</th><th>Action</th></tr></thead>
            <tbody>
              {transfers.map((transfer) => (
                <TransferRow key={transfer.transferId} transfer={transfer} onUpdate={updateTransferStatus} />
              ))}
              {transfers.length === 0 && <tr><td colSpan="7">Aucun virement à afficher.</td></tr>}
            </tbody>
          </table>
        </div>
      </section>

      <section className="section" id="assistant" aria-labelledby="assistant-title">
        <h2 id="assistant-title">Assistant</h2>
        <p>Posez une question sur vos bénéficiaires ou vos virements.</p>
        <div className="chat-history" aria-live="polite">
          {chatHistory.map((entry, index) => <p key={`${index}-${entry.role}`}><strong>{entry.role} :</strong> {entry.text}</p>)}
        </div>
        <ErrorMessage>{chatError}</ErrorMessage>
        <form className="chat-form" onSubmit={sendChat}>
          <label className="sr-only" htmlFor="chat-message">Votre question</label>
          <input id="chat-message" value={chatMessage} onChange={(event) => setChatMessage(event.target.value)} placeholder="Ex. Affiche mes bénéficiaires" />
          <button type="submit">Envoyer</button>
        </form>
      </section>
      </main>
    </>
  );
}

function TransferRow({ transfer, onUpdate }) {
  const [nextStatus, setNextStatus] = useState('EXECUTED');
  return (
    <tr>
      <td>{transfer.date}</td>
      <td>{transfer.beneficiaryId}</td>
      <td>{transfer.montant} DH</td>
      <td>{transfer.description}</td>
      <td>{transfer.type}</td>
      <td>{transfer.status}</td>
      <td>
        {transfer.status === 'PENDING' ? (
          <div className="inline-control">
            <select aria-label={`Nouvel état pour ${transfer.transferId}`} value={nextStatus} onChange={(event) => setNextStatus(event.target.value)}>
              <option value="EXECUTED">Exécuté</option><option value="REJECTED">Rejeté</option><option value="CANCELED">Annulé</option>
            </select>
            <button type="button" onClick={() => onUpdate(transfer.transferId, nextStatus)}>Modifier</button>
          </div>
        ) : '—'}
      </td>
    </tr>
  );
}
