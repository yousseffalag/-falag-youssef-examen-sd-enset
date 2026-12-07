# Application bancaire avec CQRS et Event Sourcing

POC de gestion bancaire construit autour de microservices Spring Boot. Le projet couvre la conception de l’architecture, les services techniques, les fonctionnalités métier, l’assistant conversationnel et l’interface web. Cette organisation reprend les grandes parties du rapport de projet.

## Sommaire

- [Conception du POC bancaire](#conception-du-poc-bancaire)
- [Services techniques](#services-techniques)
- [Bénéficiaires](#bénéficiaires)
- [Virements](#virements)
- [Assistant conversationnel](#assistant-conversationnel)
- [Interface Web](#interface-web)
- [Lancement en local](#lancement-en-local)
- [CI/CD et déploiement](#cicd-et-déploiement)
- [Conclusion et évolutions](#conclusion-et-évolutions)

## Conception du POC bancaire

L’application sépare la gestion des commandes de la consultation des données. Axon Server conserve les événements et permet de reconstruire l’état des agrégats. Les projections de la Query Side alimentent les bases PostgreSQL, indépendantes pour les bénéficiaires et les virements.

```mermaid
flowchart LR
    Client[Client web] --> UI[Frontend React]
    UI -->|HTTP| GW[API Gateway]
    GW --> BEN[beneficiary-service]
    GW --> TR[transfer-service]
    GW --> BOT[chat-bot-service]
    BEN -->|Commandes et événements| AX[Axon Server / Event Store]
    TR -->|Commandes et événements| AX
    BEN --> DB1[(PostgreSQL bénéficiaires)]
    TR --> DB2[(PostgreSQL virements)]
    BOT -->|Outils MCP de lecture| GW
    CFG[Config Server] -. configuration .-> BEN
    CFG -. configuration .-> TR
    EUR[Eureka] -. découverte .-> GW
    EUR -. découverte .-> BEN
    EUR -. découverte .-> TR
    EUR -. découverte .-> BOT
```

Le chemin d’écriture suit la convention du projet :

```text
Controller → DTO → Command Gateway → Command Bus → Aggregate
           → Event → Event Store → Event Handler → Read Database
```

L’agrégat valide les règles métier et décide quels événements appliquer. Les gestionnaires d’événements projettent ensuite ces événements dans le modèle de lecture. Les endpoints de consultation lisent ce modèle sans appeler les agrégats.

![Architecture globale du POC](captures-d'ecrans/architecture-globale.png)

![Diagramme de classes](captures-d'ecrans/diagramme-classes.png)

## Services techniques

| Service | Responsabilité | Port local |
| --- | --- | ---: |
| `config-service` | Centralisation de la configuration avec Spring Cloud Config | 8888 |
| `discovery-service` | Enregistrement et découverte avec Eureka | 8761 |
| `gateway-service` | Routage HTTP réactif vers les services métier et le chatbot | 8080 |
| Axon Server | Broker et Event Store | 8024, 8124 |
| PostgreSQL bénéficiaires | Modèle de lecture des bénéficiaires | 5436 |
| PostgreSQL virements | Modèle de lecture des virements | 5437 |
| pgAdmin | Administration des bases PostgreSQL | 8088 |

![Registre des services Eureka](captures-d'ecrans/eureka.png)

![Vue d’ensemble Axon Server](captures-d'ecrans/axon-overview.png)

![Événements dans l’Event Store](captures-d'ecrans/event-store-search.png)

![Base des bénéficiaires dans pgAdmin](captures-d'ecrans/pg-admin-beneficiaries-db.png)

![Base des virements dans pgAdmin](captures-d'ecrans/pg-admin-transfers-db.png)

## Bénéficiaires

Chaque bénéficiaire contient un identifiant, un nom, un prénom, un RIB et un type de personne (`PHYSICAL` ou `MORAL`). La création envoie une commande à l’agrégat, qui simule la validation du RIB avant d’émettre l’événement `BeneficiaryCreatedEvent`.

| Opération | Méthode | Endpoint |
| --- | --- | --- |
| Créer un bénéficiaire | `POST` | `/api/beneficiaries/commands/create` |
| Lister les bénéficiaires | `GET` | `/api/beneficiaries/queries/all` |
| Chercher par identifiant | `GET` | `/api/beneficiaries/queries/{id}` |

![Documentation Swagger des bénéficiaires](captures-d'ecrans/swagger-ui-beneficiary-service.png)

![Création d’un bénéficiaire](captures-d'ecrans/test-beneficiary-create.png)

![Consultation des bénéficiaires](captures-d'ecrans/test-beneficiary-getAll.png)

## Virements

Un virement contient le bénéficiaire, le RIB débité, le montant, la description, la date, le type (`NORMAL` ou `INSTANT`) et l’état. L’agrégat refuse les montants inférieurs ou égaux à 100 DH et simule la vérification du solde disponible.

Tout virement commence à l’état `PENDING`. Les transitions permises sont :

```mermaid
stateDiagram-v2
    [*] --> PENDING
    PENDING --> EXECUTED
    PENDING --> REJECTED
    PENDING --> CANCELED
```

| Opération | Méthode | Endpoint |
| --- | --- | --- |
| Créer un virement | `POST` | `/api/transfers/commands/create` |
| Lister les virements | `GET` | `/api/transfers/queries/all` |
| Chercher par identifiant | `GET` | `/api/transfers/queries/{id}` |
| Lister par bénéficiaire | `GET` | `/api/transfers/queries/beneficiary/{id}` |
| Modifier l’état | `PUT` | `/api/transfers/commands/{id}/status` |

![Documentation Swagger des virements](captures-d'ecrans/swagger-ui-transfers-service.png)

![Test des opérations de virement](captures-d'ecrans/test-transfers.png)

## Assistant conversationnel

`chat-bot-service` fournit un endpoint de conversation et un serveur MCP. Les outils `list_beneficiaries` et `list_transfers` sont en lecture seule et consultent les modèles de lecture via Gateway. L’assistant utilise l’API Responses d’OpenAI ; sa clé est fournie par variable d’environnement et n’est pas enregistrée dans Git.

| Usage | Méthode | Endpoint |
| --- | --- | --- |
| Envoyer une question | `POST` | `/api/chat` |
| Découvrir les outils MCP | `POST` | `/mcp` avec `tools/list` |

![Exemple de réponse de l’assistant](captures-d'ecrans/chat-bot-reponse.png)

## Interface Web

Le frontend React regroupe trois sections accessibles depuis le header : bénéficiaires, virements et assistant. Il permet de créer et consulter des bénéficiaires, créer des virements, modifier l’état d’un virement en attente et interroger le chatbot. En mode développement, Vite relaie les appels `/api` vers Gateway.

![Gestion des bénéficiaires dans le frontend](captures-d'ecrans/beneficiaires-frontend.png)

![Gestion des virements dans le frontend](captures-d'ecrans/virement-frontend.png)

## Lancement en local

### Prérequis

- Java 21 et Maven
- Node.js et npm
- Docker Desktop avec Docker Compose

### Infrastructure et services IntelliJ

Le lancement Compose par défaut ne démarre que l’infrastructure. Les microservices Spring restent exécutés localement depuis IntelliJ.

```bash
docker compose up -d
```

Lance ensuite les applications dans IntelliJ dans cet ordre :

1. `config-service` — `http://localhost:8888`
2. `discovery-service` — `http://localhost:8761`
3. `gateway-service` — `http://localhost:8080`
4. `beneficiary-service` — `http://localhost:8085`
5. `transfer-service` — `http://localhost:8086`
6. `chat-bot-service` — `http://localhost:8087`

Pour lancer l’interface React :

```bash
cd frontend
npm ci
npm run dev
```

Ouvre ensuite `http://localhost:5173`.

La clé OpenAI doit être fournie dans l’environnement local sous le nom `OPENAI_API_KEY`. Pour Compose, tu peux créer un `.env` à la racine à partir de [.env.example](.env.example), puis remplacer les valeurs de démonstration. Les fichiers `.env` sont ignorés par Git.

### Lancer aussi les applications dans Docker

Un Dockerfile partagé construit les six services Spring et le frontend. Aucun Dockerfile séparé n’est utilisé par microservice. Ce profil reste optionnel pour préserver le lancement IntelliJ :

```bash
docker compose --profile apps up --build -d
```

Le frontend conteneurisé est alors accessible sur `http://localhost:3000`.

## CI/CD et déploiement

Le workflow [`.github/workflows/ci-cd.yml`](.github/workflows/ci-cd.yml) :

1. compile et teste les modules Spring avec `mvn clean verify` ;
2. installe les dépendances Node avec `npm ci` et construit React ;
3. valide le fichier Docker Compose ;
4. sur un push vers `main` ou `master`, construit les images avec le Dockerfile partagé et les publie dans GitHub Container Registry ;
5. déploie ces images sur un hôte Linux avec Docker Compose si les secrets de déploiement sont configurés.

Pour activer le déploiement distant, l’hôte doit disposer de Docker Engine et du plugin Compose. L’utilisateur SSH doit pouvoir lancer Docker et écrire dans `~/banking-cqrs`. Ajouter dans **GitHub → Settings → Secrets and variables → Actions** :

- `DEPLOY_HOST`, `DEPLOY_USER`, `DEPLOY_SSH_KEY`, `DEPLOY_KNOWN_HOSTS` ; `DEPLOY_PORT` est facultatif (22 par défaut) ;
- `GHCR_USERNAME` et `GHCR_READ_TOKEN` avec la permission `read:packages` ;
- `POSTGRES_PASSWORD`, `PGADMIN_DEFAULT_EMAIL`, `PGADMIN_DEFAULT_PASSWORD` et `OPENAI_API_KEY`.

Sans ces secrets, les vérifications et la publication des images continuent, mais le déploiement distant est ignoré. Les secrets ne sont pas stockés dans le dépôt.

## Conclusion et évolutions

Ce POC réunit la séparation Command/Query, la persistance des événements, les projections PostgreSQL, la découverte et le routage des services, un assistant MCP en lecture seule, ainsi qu’une interface web. La validation du RIB et du solde reste simulée. Les évolutions possibles sont le branchement à des services bancaires réels, l’authentification des utilisateurs et l’ajout de tests d’intégration exécutés avec l’infrastructure.
