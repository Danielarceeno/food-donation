# Dependencias locais

`maven/` e um repositorio Maven com o jjwt `0.13.0-donation.1`, uma versao
**nao oficial** do [jjwt](https://github.com/jwtk/jjwt) 0.13.0 (Apache 2.0).

Ela limita o tamanho do payload descomprimido e corrige a CVE-2026-142242
(GHSA-j78m-9g88-c867), que ainda nao tem correcao publicada. O codigo e um
backport do PR [jwtk/jjwt#1093](https://github.com/jwtk/jjwt/pull/1093), de
Deepak Agrawal.

As mudancas em relacao a tag `0.13.0` estao em `jjwt-0.13.0-donation.1.patch`.
Para gerar os jars de novo:

```bash
git clone --branch 0.13.0 https://github.com/jwtk/jjwt.git
cd jjwt
git apply ../food-donation/libs/jjwt-0.13.0-donation.1.patch
./mvnw verify
```

Nao use `mvn deploy` no jjwt: o plugin dele envia para a Sonatype. Use
`deploy:deploy-file` apontando para `libs/maven`.

Quando sair uma versao oficial corrigida, troque `jjwt.version` no `pom.xml`,
apague esta pasta, o bloco `repositories` do `pom.xml` e o `COPY libs` do
`Dockerfile`.
