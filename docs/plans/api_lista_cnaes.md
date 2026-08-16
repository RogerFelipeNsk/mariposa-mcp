assim é feita a chamada pra buscar todos os cnaes, podemos buscar a lista completa e salvar em json localmente, e depois subir no banco, em uma collections nossa mesmo, e utilizamos ela para nao ter q ficar chamando a api e usando créditos

const url = 'https://api.listacnae.com.br/v1/todosCnaes';
const bearerToken = 'SEU_TOKEN_AQUI'; // Insira o token gerado.

let q = { method: "GET", headers: { "Authorization": `Bearer ${bearerToken}`}};
fetch(url,q).then(r => r.json()).then(dados => {
console.log(dados); // Todos os CNAEs.
}).catch(erro => {
console.log(erro); // Tratamento de erros.
});