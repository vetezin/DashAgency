FROM node:22-alpine

WORKDIR /app

COPY package*.json ./
RUN npm ci

COPY . .

ARG INTERNAL_API_BASE_URL=http://backend:8000
ENV INTERNAL_API_BASE_URL=${INTERNAL_API_BASE_URL}
RUN npm run build

ENV NODE_ENV=production
EXPOSE 3000

CMD ["npm", "run", "start"]
