# Application bancaire — CQRS et Event Sourcing

POC bancaire construit avec Spring Boot, Spring Cloud et Axon Framework. L’application permet de gérer des bénéficiaires et des virements, de consulter leurs données par des modèles de lecture, et de poser des questions à un assistant conversationnel.

## Architecture

```mermaid
flowchart LR
    UI[Frontend React] -->|HTTP| GW[API Gateway]
    GW --> BEN[beneficiary-service]
    GW --> TR[transfer-service]
    GW --> BOT[chat-bot-service]
    BEN --> AX[Axon Server\nEvent Store]
    TR --> AX
    BEN --> DB1[(PostgreSQL\nbeneficiaries_db)]
    TR --> DB2[(PostgreSQL\ntransfers_db)]
    BOT -->|MCP lecture seule| GW
    CFG[Config Server] -. configuration .-> BEN
    CFG -. configuration .-> TR
    EUREKA[Eureka Server] -. découverte .-> GW
    EUREKA -. découverte .-> BEN
    EUREKA -. découverte .-> TR
    EUREKA -. découverte .-> BOT
```

Les commandes et les requêtes sont séparées. Une commande passe par `Controller → DTO/Command → CommandGateway → Aggregate → Event`. L’agrégat décide si la commande est autorisée, puis l’événement est conservé par Axon Server. Les gestionnaires de la partie Query projettent les événements vers PostgreSQL pour les consultations.

## Services

| Service | Rôle | Port local |
| --- | --- | ---: |
| `config-service` | Configuration centralisée Spring Cloud Config | 8888 |
| `discovery-service` | Registre Eureka | 8761 |
| `gateway-service` | Routage HTTP réactif vers les services métier et le chatbot | 8080 |
| `beneficiary-service` | Création et consultation des bénéficiaires | 8085 |
| `transfer-service` | Création, consultation et changement d’état des virements | 8086 |
| `chat-bot-service` | Assistant OpenAI avec outils MCP en lecture seule | 8087 |
| `frontend` | Interface React | 5173 (Vite), 3000 (Docker) |

### Fonctionnalités métier

- **Bénéficiaires** : nom, prénom, RIB et type `PHYSICAL` ou `MORAL`. La création vérifie le RIB par une simulation de service externe.
- **Virements** : bénéficiaire, RIB débité, montant, description, date et type `NORMAL` ou `INSTANT`. Le montant doit dépasser 100 DH ; le contrôle du solde est simulé.
- **États** : un virement créé est `PENDING`. Depuis cet état, les transitions autorisées sont `EXECUTED`, `REJECTED` et `CANCELED`.
- **Assistant** : consulte bénéficiaires et virements au moyen des outils MCP du chatbot. Les outils n’exposent pas de commande d’écriture.

## API REST

Les appels du frontend passent par Gateway sur `http://localhost:8080`.

| Opération | Méthode et URL |
| --- | --- |
| Lister les bénéficiaires | `GET /api/beneficiaries/queries/all` |
| Chercher un bénéficiaire par identifiant | `GET /api/beneficiaries/queries/{id}` |
| Créer un bénéficiaire | `POST /api/beneficiaries/commands/create` |
| Lister les virements | `GET /api/transfers/queries/all` |
| Chercher un virement par identifiant | `GET /api/transfers/queries/{id}` |
| Lister les virements d’un bénéficiaire | `GET /api/transfers/queries/beneficiary/{id}` |
| Créer un virement | `POST /api/transfers/commands/create` |
| Modifier l’état d’un virement | `PUT /api/transfers/commands/{id}/status` |
| Interroger l’assistant | `POST /api/chat` |

Swagger est disponible sur `/swagger-ui.html` pour les services Spring qui l’exposent.

## Lancer en local avec IntelliJ

Prérequis : Java 21, Maven, Node.js et Docker Compose.

1. Démarrer l’infrastructure :

   ```bash
   docker compose up -d
   ```

   Ce lancement par défaut démarre Axon Server (`8024`, `8124`), PostgreSQL des bénéficiaires (`5436`), PostgreSQL des virements (`5437`) et pgAdmin (`8088`).

2. Dans IntelliJ, lancer les applications dans cet ordre : `config-service`, `discovery-service`, `gateway-service`, `beneficiary-service`, `transfer-service`, puis `chat-bot-service`.
3. Pour l’interface React :

   ```bash
   cd frontend
   npm ci
   npm run dev
   ```

   Ouvrir `http://localhost:5173`. Le serveur Vite relaie `/api` vers Gateway.

La clé OpenAI doit être fournie par variable d’environnement `OPENAI_API_KEY` ou dans une configuration locale ignorée par Git. Ne jamais ajouter de clé réelle au dépôt.

## Docker et Compose

Un seul [Dockerfile](Dockerfile) partagé construit tous les modules Spring en sélectionnant `MODULE`. Il construit aussi le frontend React. Aucun Dockerfile propre à chaque microservice n’est nécessaire.

Le profil `apps` est facultatif. Pour construire et lancer toute l’application dans Docker :

```bash
docker compose --profile apps up --build -d
```

Sans ce profil, seuls Axon, les bases et pgAdmin démarrent ; les applications restent lançables dans IntelliJ. Les paramètres de développement sont modifiables via un fichier local `.env`, à créer depuis [.env.example](.env.example). Ce fichier `.env` est ignoré par Git.

## Pipeline CI/CD

Le workflow [`.github/workflows/ci-cd.yml`](.github/workflows/ci-cd.yml) :

1. compile et teste les modules Spring avec `mvn clean verify` ;
2. installe les dépendances Node et construit le frontend avec `npm ci` et `npm run build` ;
3. valide la configuration Docker Compose ;
4. sur un push vers `main` ou `master`, construit les images avec le Dockerfile partagé et les publie dans GitHub Container Registry ;
5. déploie les images avec Docker Compose sur un hôte Linux si les secrets de déploiement sont configurés.

Pour activer le déploiement distant, l’hôte doit avoir Docker Engine et Compose, et l’utilisateur SSH doit pouvoir lancer Docker et écrire dans `~/banking-cqrs`. Ajouter dans **GitHub → Settings → Secrets and variables → Actions** :

- `DEPLOY_HOST`, `DEPLOY_USER`, `DEPLOY_SSH_KEY`, `DEPLOY_KNOWN_HOSTS` ; `DEPLOY_PORT` est facultatif (22 par défaut) ;
- `GHCR_USERNAME` et `GHCR_READ_TOKEN` avec permission `read:packages` ;
- `POSTGRES_PASSWORD`, `PGADMIN_DEFAULT_EMAIL`, `PGADMIN_DEFAULT_PASSWORD` et `OPENAI_API_KEY`.

Si ces secrets de déploiement ne sont pas configurés, les étapes CI et publication d’images s’exécutent, mais le déploiement distant est ignoré.

## Captures d’écran

Les captures existantes se trouvent dans [`captures-d'ecrans/`](captures-d'ecrans/). Pour en ajouter une, placer le fichier dans ce dossier puis ajouter une ligne d’image correspondante ci-dessous.

<details>
<summary>Architecture et diagrammes</summary>

![Architecture globale](captures-d'ecrans/architecture-globale.png)

![Diagramme de classes](captures-d'ecrans/diagramme-classes.png)
</details>

<details>
<summary>Interface React et assistant</summary>

![Interface bénéficiaires](captures-d'ecrans/beneficiaires-frontend.png)

![Interface virements](captures-d'ecrans/virement-frontend.png)

![Réponse du chatbot](captures-d'ecrans/chat-bot-reponse.png)
</details>

<details>
<summary>API, tests et services</summary>

![Swagger bénéficiaires](captures-d'ecrans/swagger-ui-beneficiary-service.png)

![Swagger virements](captures-d'ecrans/swagger-ui-transfers-service.png)

![Création bénéficiaire](captures-d'ecrans/test-beneficiary-create.png)

![Consultation bénéficiaires](captures-d'ecrans/test-beneficiary-getAll.png)

![Test virements](captures-d'ecrans/test-transfers.png)

![Eureka](captures-d'ecrans/eureka.png)
</details>

<details>
<summary>Axon Server et PostgreSQL</summary>

![Vue Axon Server](captures-d'ecrans/axon-overview.png)

![Recherche Event Store](captures-d'ecrans/event-store-search.png)

![Base des bénéficiaires dans pgAdmin](captures-d'ecrans/pg-admin-beneficiaries-db.png)

![Base des virements dans pgAdmin](captures-d'ecrans/pg-admin-transfers-db.png)
</details>
