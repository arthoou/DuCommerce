# DuCommerce

Mod de comércio para Minecraft 1.21.1, NeoForge e Java 21.

Disponibiliza caixa de venda, caixa registradora, vitrine e prateleira de vendas.
O proprietário escolhe produto e preço e mantém o estoque pela interface do bloco.
Clientes conferem quantidade, saldo e total antes de comprar.

O pagamento usa DuCurrency 1.4.1 ou posterior. As mesmas ofertas ficam disponíveis
no Paybro do DuOS 1.10.1 quando o jogador está até 8 blocos da loja. Compras
registram comprovantes persistentes e recusam preço alterado, estoque insuficiente,
inventário cheio e saldo insuficiente.

## Instalação

Instale DuCommerce e DuCurrency em `mods/` no cliente e no servidor. DuOS é
opcional para usar as interfaces dos próprios blocos.

## Build

```sh
./gradlew build
```

O Gradle baixa a API do DuCurrency da release pública `v1.4.1`, verificando
seu SHA-256. Essa dependência serve para compilação e para o cliente de
desenvolvimento; ela não é incluída dentro do JAR final do DuCommerce.
O checkout compila sem depender dos diretórios locais de outro projeto.

As receitas da vitrine e da prateleira aparecem no livro de receitas; ambos os
blocos também estão na aba criativa DuCommerce.
