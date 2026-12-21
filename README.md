# kbot
devops from scratch

## CI/CD

Push to `develop` → GitHub Actions → image in ghcr.io → tag bump in `helm/values.yaml` → ArgoCD syncs Kubernetes.

```mermaid
flowchart LR
    dev([Developer]) -- "git push develop" --> gh[(GitHub repo<br/>branch develop)]
    gh -- "trigger" --> ci

    subgraph GA[GitHub Actions: KBOT-CICD]
        ci[CI<br/>make test<br/>make image<br/>make push] --> cd[CD<br/>sed tag in helm/values.yaml<br/>git commit + push]
    end

    ci -- "docker push<br/>ghcr.io/artemkuliniak/kbot:VERSION-linux-amd64" --> ghcr[(ghcr.io)]
    cd -- "commit new tag" --> gh
    gh -- "poll helm/" --> argo[ArgoCD]
    argo -- "helm sync" --> k8s[[Kubernetes<br/>Deployment kbot]]
    ghcr -- "pull image" --> k8s
    k8s <-- "Telegram API" --> tg([Telegram bot])
```

Image reference is built from `helm/values.yaml`:
`{registry}/{repository}:{tag}-{os}-{arch}`, e.g. `ghcr.io/artemkuliniak/kbot:v1.0.0-106879e-linux-amd64`.

Deploy with ArgoCD:

```bash
kubectl create namespace demo
read -s -p "TELE_TOKEN: " T && echo; kubectl -n demo create secret generic kbot --from-literal=token="$T"; unset T
kubectl apply -f argocd/application.yaml
```
